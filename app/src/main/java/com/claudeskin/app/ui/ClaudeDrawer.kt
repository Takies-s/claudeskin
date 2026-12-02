package com.claudeskin.app.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

@Composable
fun ClaudeDrawer(
    open: Boolean,
    conversations: List<Conversation>,
    activeId: String?,
    onNewChat: () -> Unit,
    onSelectChat: (String) -> Unit,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current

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
            enter = slideInHorizontally(animationSpec = tween(280)) { -it },
            exit = slideOutHorizontally(animationSpec = tween(220)) { -it },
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
                        fontFamily = FontFamily.Serif,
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

                val sections = listOf(
                    Icons.Outlined.FolderOpen to "Projects",
                    Icons.Outlined.Code to "Code",
                    Icons.Outlined.Layers to "Artifacts",
                    Icons.Filled.Send to "Dispatch",
                    Icons.Outlined.People to "Cowork",
                )
                sections.forEach { (icon, label) ->
                    ClaudeDrawerItem(
                        icon = icon,
                        label = label,
                        selected = false,
                        onClick = {
                            Toast.makeText(
                                context,
                                "$label isn't included in this skin build.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }

                Text(
                    text = "Recents",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                    modifier = Modifier.padding(start = 22.dp, top = 18.dp, bottom = 6.dp),
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(
                        conversations.sortedByDescending { it.updatedAt },
                        key = { it.id },
                    ) { convo ->
                        ClaudeDrawerChatRow(
                            conversation = convo,
                            selected = convo.id == activeId,
                            onClick = { onSelectChat(convo.id) },
                        )
                    }
                    if (conversations.isEmpty()) {
                        item {
                            Text(
                                text = "No chats yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClaudeMuted,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                            )
                        }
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
                            text = "OpenRouter settings",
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
}

@Composable
private fun ClaudeDrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ClaudeSurfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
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
        )
    }
}

@Composable
private fun ClaudeDrawerChatRow(
    conversation: Conversation,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ClaudeSurfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (selected) ClaudeOrange else ClaudeMuted.copy(alpha = 0.55f)),
        )
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = conversation.title.ifBlank { "New chat" },
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
