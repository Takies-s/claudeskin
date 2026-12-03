package com.claudeskin.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

/**
 * The Code tab. Claude Code sessions are created on Anthropic's servers and
 * synced to the phone, which a local OpenRouter skin can't do, so this screen
 * offers the honest alternative: start a coding chat here, or use the official
 * app for device sessions.
 */
@Composable
fun ClaudeCodeScreen(
    conversations: List<Conversation>,
    onOpenChat: (String) -> Unit,
    onStartCodingChat: () -> Unit,
) {
    val codingChats = conversations.filter { chat ->
        chat.messages.any { message ->
            message.content.contains("```") ||
                chat.title.contains("code", ignoreCase = true) ||
                chat.title.contains("function", ignoreCase = true) ||
                chat.title.contains("bug", ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ClaudeScreenHeader(title = "Code")
        }
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ClaudeSurfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Devices,
                                contentDescription = null,
                                tint = ClaudeDark,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(modifier = Modifier.size(12.dp))
                        Text(
                            text = "Device sessions",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = ClaudeDark,
                        )
                    }
                    Text(
                        text = "Starting a Claude Code session on your computer needs an Anthropic " +
                            "account. This skin talks to OpenRouter, so it can pair with you on code " +
                            "in a chat instead.",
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
                            .clickable(onClick = onStartCodingChat),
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
                                text = "Start a coding chat",
                                style = MaterialTheme.typography.labelLarge,
                                color = ClaudeDark,
                            )
                        }
                    }
                }
            }
        }

        if (codingChats.isNotEmpty()) {
            item {
                Text(
                    text = "Code chats",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    ),
                    color = ClaudeMuted,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
            }
            items(codingChats, key = { it.id }) { chat ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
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
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Use the official Claude app for sessions that start on your desktop or " +
                    "run on Anthropic's cloud.",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 16.dp),
            )
        }
    }
}
