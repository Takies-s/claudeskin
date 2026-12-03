package com.claudeskin.app.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.claudeskin.app.data.Artifact
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.artifactsOf
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

@Composable
fun ClaudeArtifactsScreen(
    conversations: List<Conversation>,
    onBack: (() -> Unit)? = null,
    onOpenConversation: (String) -> Unit,
) {
    val artifacts = remember(conversations) { artifactsOf(conversations) }
    var open by remember { mutableStateOf<Artifact?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream),
    ) {
        ClaudeScreenHeader(title = "Artifacts", onBack = onBack)

        Text(
            text = if (artifacts.isEmpty()) {
                "Code blocks from your chats show up here, ready to copy or share."
            } else {
                "${artifacts.size} artifact${if (artifacts.size == 1) "" else "s"} extracted from your chats"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.size(14.dp))

        if (artifacts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = ClaudeOutline,
                        modifier = Modifier.size(46.dp),
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text("Nothing yet", color = ClaudeMuted)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(artifacts, key = { "${it.messageId}-${it.index}" }) { artifact ->
                    ArtifactCard(
                        artifact = artifact,
                        onClick = { open = artifact },
                        onOpenChat = { onOpenConversation(artifact.conversationId) },
                    )
                }
            }
        }
    }

    open?.let { artifact ->
        ArtifactDialog(artifact = artifact, onDismiss = { open = null })
    }
}

@Composable
private fun ArtifactCard(
    artifact: Artifact,
    onClick: () -> Unit,
    onOpenChat: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = artifact.language?.uppercase()?.ifBlank { "CODE" } ?: "CODE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeOrange,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Open chat",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenChat)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = artifact.code.lineSequence().take(3).joinToString("\n"),
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = ClaudeDark,
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = artifact.conversationTitle,
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtifactDialog(artifact: Artifact, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ClaudeCream,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = artifact.language?.uppercase()?.ifBlank { "CODE" } ?: "CODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeOrange,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = if (copied) "Copied" else "Copy",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(artifact.code))
                                copied = true
                            }
                            .padding(6.dp),
                    )
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, artifact.code)
                                }
                                context.startActivity(
                                    Intent.createChooser(send, "Share artifact")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                            .padding(6.dp),
                    )
                }
                Spacer(modifier = Modifier.size(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                        .horizontalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = artifact.code,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            color = ClaudeDark,
                        ),
                        softWrap = false,
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Surface(
                    shape = CircleShape,
                    color = ClaudeSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                ) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClaudeDark,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SectionPlaceholder(title: String, body: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream),
    ) {
        ClaudeScreenHeader(title = title, onBack = onBack)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = ClaudeMuted,
            modifier = Modifier.padding(24.dp),
        )
    }
}
