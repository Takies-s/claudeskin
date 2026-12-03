package com.claudeskin.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ArtTrack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import com.claudeskin.app.theme.ClaudeSerif
import com.claudeskin.app.theme.ClaudeSans
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.Project
import com.claudeskin.app.theme.ClaudeBubbleUser
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant
import java.util.Calendar

@Composable
fun ClaudeDrawer(
    open: Boolean,
    conversations: List<Conversation>,
    projects: List<Project>,
    activeId: String?,
    onNewChat: () -> Unit,
    onSelectChat: (String) -> Unit,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenCode: () -> Unit,
    onOpenArtifacts: () -> Unit,
    onRenameChat: (String, String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onUnavailable: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Conversation?>(null) }
    var deleting by remember { mutableStateOf<Conversation?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(160)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(onClick = onClose),
            )
        }

        AnimatedVisibility(
            visible = open,
            enter = slideInHorizontally(animationSpec = ClaudeMotion.spatial()) { -it },
            exit = slideOutHorizontally(animationSpec = ClaudeMotion.spatial()) { -it },
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 340.dp)
                    .fillMaxHeight()
                    .background(ClaudeCream)
                    .statusBarsPadding(),
            ) {
                Text(
                    text = "Claude",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ClaudeSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                    ),
                    color = ClaudeDark,
                    modifier = Modifier.padding(start = 22.dp, top = 20.dp, bottom = 14.dp),
                )

                ClaudeDrawerItem(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = "Chats",
                    selected = true,
                    onClick = onClose,
                )

                ClaudeDrawerItem(
                    icon = Icons.Outlined.FolderOpen,
                    label = "Projects",
                    badge = projects.size.takeIf { it > 0 }?.toString(),
                    onClick = {
                        onClose()
                        onOpenProjects()
                    },
                )
                ClaudeDrawerItem(
                    icon = Icons.Outlined.Code,
                    label = "Code",
                    onClick = {
                        onClose()
                        onOpenCode()
                    },
                )
                ClaudeDrawerItem(
                    icon = Icons.Outlined.ArtTrack,
                    label = "Artifacts",
                    onClick = {
                        onClose()
                        onOpenArtifacts()
                    },
                )
                ClaudeDrawerItem(
                    icon = Icons.Outlined.Send,
                    label = "Dispatch",
                    onClick = {
                        onClose()
                        onUnavailable("Dispatch needs Anthropic's cloud tasks — not available in a local skin.")
                    },
                )
                ClaudeDrawerItem(
                    icon = Icons.Outlined.People,
                    label = "Cowork",
                    onClick = {
                        onClose()
                        onUnavailable("Cowork needs an Anthropic workspace — not available in a local skin.")
                    },
                )
                ClaudeDrawerItem(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Skills",
                    onClick = {
                        onClose()
                        onUnavailable("Skills are Anthropic-account content — not available in a local skin.")
                    },
                )
                ClaudeDrawerItem(
                    icon = Icons.Outlined.Extension,
                    label = "Connectors",
                    onClick = {
                        onClose()
                        onUnavailable("Connectors link third-party accounts to Anthropic — not available in a local skin.")
                    },
                )

                Text(
                    text = "Recents",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                    modifier = Modifier.padding(start = 22.dp, top = 14.dp, bottom = 6.dp),
                )

                val filtered = remember(conversations, query) {
                    if (query.isBlank()) {
                        conversations
                    } else {
                        conversations.filter { convo ->
                            convo.title.contains(query, ignoreCase = true) ||
                                convo.messages.any { it.content.contains(query, ignoreCase = true) }
                        }
                    }.sortedByDescending { it.updatedAt }
                }
                val groups = remember(filtered) { groupByDay(filtered) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 6.dp),
                ) {
                    groups.forEach { (label, chats) ->
                        item(key = "header-$label") {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = ClaudeMuted,
                                modifier = Modifier.padding(start = 22.dp, top = 10.dp, bottom = 4.dp),
                            )
                        }
                        items(chats, key = { it.id }) { convo ->
                            ClaudeDrawerChatRow(
                                conversation = convo,
                                selected = convo.id == activeId,
                                onClick = { onSelectChat(convo.id) },
                                onLongClick = { editing = convo },
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = if (conversations.isEmpty()) "No chats yet" else "No matches",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClaudeMuted,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, ClaudeOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                            text = "Search chats",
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

                HorizontalDivider(color = ClaudeOutline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ClaudeSurfaceVariant,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSettings),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            ClaudeStarburst(modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.size(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenSettings),
                    ) {
                        Text(
                            text = "Local account",
                            style = MaterialTheme.typography.labelLarge,
                            color = ClaudeDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Provider settings",
                            style = MaterialTheme.typography.labelSmall,
                            color = ClaudeMuted,
                        )
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = ClaudeDark,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onNewChat),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = "New chat",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }

    editing?.let { convo ->
        RenameChatDialog(
            initial = convo.title,
            onDismiss = { editing = null },
            onRename = { title ->
                onRenameChat(convo.id, title)
                editing = null
            },
            onDelete = {
                editing = null
                deleting = convo
            },
        )
    }

    deleting?.let { convo ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = ClaudeCream,
            title = { Text("Delete chat?", style = MaterialTheme.typography.titleMedium, color = ClaudeDark) },
            text = {
                Text(
                    "“${convo.title.ifBlank { "New chat" }}” and its messages will be removed from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClaudeMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteChat(convo.id)
                    deleting = null
                }) {
                    Text("Delete", color = ClaudeOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("Cancel", color = ClaudeMuted)
                }
            },
        )
    }
}

@Composable
private fun RenameChatDialog(
    initial: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClaudeCream,
        title = { Text("Chat options", style = MaterialTheme.typography.titleMedium, color = ClaudeDark) },
        text = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ClaudeOutline),
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it.take(120) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = ClaudeDark),
                    cursorBrush = SolidColor(ClaudeOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onRename(value) },
                enabled = value.isNotBlank(),
            ) {
                Text("Rename", color = ClaudeOrange)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = ClaudeMuted)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = ClaudeMuted)
                }
            }
        },
    )
}

@Composable
private fun ClaudeDrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ClaudeSurfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ClaudeDark,
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = ClaudeDark,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClaudeDrawerChatRow(
    conversation: Conversation,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ClaudeSurfaceVariant else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (selected) ClaudeOrange else ClaudeMuted.copy(alpha = 0.55f)),
        )
        Spacer(modifier = Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = conversation.title.ifBlank { "New chat" },
                style = MaterialTheme.typography.bodyMedium,
                color = ClaudeDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val preview = conversation.messages.lastOrNull { it.content.isNotBlank() }?.content
            if (!preview.isNullOrBlank()) {
                Text(
                    text = preview.replace('\n', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Groups recents the way Claude does: Today, Yesterday, then by recency. */
internal fun groupByDay(
    conversations: List<Conversation>,
    now: Long = System.currentTimeMillis(),
): List<Pair<String, List<Conversation>>> {
    val today = startOfDay(now)
    val yesterday = today - 86_400_000L
    val week = today - 6 * 86_400_000L

    val buckets = linkedMapOf<String, MutableList<Conversation>>()
    conversations.sortedByDescending { it.updatedAt }.forEach { convo ->
        val label = when {
            convo.updatedAt >= today -> "Today"
            convo.updatedAt >= yesterday -> "Yesterday"
            convo.updatedAt >= week -> "Previous 7 days"
            else -> "Older"
        }
        buckets.getOrPut(label) { mutableListOf() } += convo
    }
    return buckets.map { it.key to it.value.toList() }
}

private fun startOfDay(time: Long): Long = Calendar.getInstance().apply {
    timeInMillis = time
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis
