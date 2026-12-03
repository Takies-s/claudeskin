package com.claudeskin.app.ui

import android.content.Intent
import android.webkit.WebView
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.claudeskin.app.data.Artifact
import com.claudeskin.app.data.ArtifactContent
import com.claudeskin.app.data.ArtifactKind
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.artifactsMatching
import com.claudeskin.app.data.content
import com.claudeskin.app.data.previewHtml
import com.claudeskin.app.data.teaser
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMono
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
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf<ArtifactKind?>(null) }
    var open by remember { mutableStateOf<Artifact?>(null) }

    val all = remember(conversations) { artifactsMatching(conversations, null, "") }
    val shown = remember(conversations, kind, query) { artifactsMatching(conversations, kind, query) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream),
    ) {
        ClaudeScreenHeader(title = "Artifacts", onBack = onBack)

        Text(
            text = if (all.isEmpty()) {
                "Code and pages from your chats land here, ready to preview, copy or share."
            } else {
                "${all.size} artifact${if (all.size == 1) "" else "s"} extracted from your chats"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.size(12.dp))

        ArtifactSearch(value = query, onValueChange = { query = it })

        Spacer(modifier = Modifier.size(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    label = "All",
                    count = all.size,
                    selected = kind == null,
                    onClick = { kind = null },
                )
            }
            items(ArtifactKind.entries) { entry ->
                val count = remember(all, entry) { all.count { it.content().kind == entry } }
                FilterChip(
                    label = entry.label,
                    count = count,
                    selected = kind == entry,
                    onClick = { kind = if (kind == entry) null else entry },
                )
            }
        }

        Spacer(modifier = Modifier.size(12.dp))

        when {
            all.isEmpty() -> Box(modifier = Modifier.weight(1f)) { EmptyArtifacts() }
            shown.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text("No artifacts match that filter.", color = ClaudeMuted)
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(shown, key = { "${it.conversationId}-${it.messageId}-${it.index}" }) { artifact ->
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
        ArtifactViewer(
            content = artifact.content(),
            onDismiss = { open = null },
            onOpenChat = {
                open = null
                onOpenConversation(artifact.conversationId)
            },
        )
    }
}

@Composable
private fun EmptyArtifacts() {
    Box(
        modifier = Modifier.fillMaxSize(),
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
            Text(
                text = "Ask Claude for a page, a script or a query.",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
            )
        }
    }
}

@Composable
private fun ArtifactSearch(value: String, onValueChange: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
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
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                cursorBrush = SolidColor(ClaudeOrange),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "Search artifacts",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClaudeMuted,
                            )
                        }
                        inner()
                    }
                },
            )
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear search",
                    tint = ClaudeMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .clickable { onValueChange("") },
                )
            }
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) ClaudeDark else Color.White,
        border = BorderStroke(1.dp, if (selected) Color.Transparent else ClaudeOutline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = if (count > 0) "$label $count" else label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) Color.White else ClaudeDark,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun ArtifactCard(
    artifact: Artifact,
    onClick: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val content = artifact.content()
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
                    text = content.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ClaudeDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = (content.language ?: content.kind.label).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeOrange,
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = teaser(content.code),
                style = TextStyle(
                    fontFamily = ClaudeMono,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = ClaudeMuted,
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.size(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = artifact.conversationTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (artifact.conversationUpdatedAt > 0) {
                    Text(
                        text = relativeTime(artifact.conversationUpdatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                }
                Text(
                    text = "Open chat",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenChat)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
    }
}

/** Full-screen artifact viewer: preview for pages, monospace source for the rest. */
@Composable
fun ArtifactViewer(
    content: ArtifactContent,
    onDismiss: () -> Unit,
    onOpenChat: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showPreview by remember(content) { mutableStateOf(content.isPreviewable) }
    var copied by remember(content) { mutableStateOf(false) }
    val preview = remember(content) { content.previewHtml() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = ClaudeCream,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = content.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ClaudeDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = (content.language ?: content.kind.label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ClaudeMuted,
                        )
                    }
                    IconButton(
                        icon = Icons.Filled.Close,
                        description = "Close artifact",
                        onClick = onDismiss,
                    )
                }

                if (content.isPreviewable) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ModeChip("Preview", showPreview) { showPreview = true }
                        ModeChip("Code", !showPreview) { showPreview = false }
                    }
                    Spacer(modifier = Modifier.size(10.dp))
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (showPreview && preview != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, ClaudeOutline),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = false
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        setBackgroundColor(0xFFFAF9F5.toInt())
                                        loadDataWithBaseURL(null, preview, "text/html", "utf-8", null)
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, ClaudeOutline),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = content.code,
                                    style = TextStyle(
                                        fontFamily = ClaudeMono,
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                        color = ClaudeDark,
                                    ),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = ClaudeOutline, modifier = Modifier.padding(top = 12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionPill(
                        icon = Icons.Outlined.ContentCopy,
                        label = if (copied) "Copied" else "Copy",
                    ) {
                        clipboard.setText(AnnotatedString(content.code))
                        copied = true
                    }
                    ActionPill(icon = Icons.Outlined.Share, label = "Share") {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, content.title)
                            putExtra(Intent.EXTRA_TEXT, content.code)
                        }
                        context.startActivity(
                            Intent.createChooser(intent, "Share artifact")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                    if (onOpenChat != null) {
                        ActionPill(icon = Icons.AutoMirrored.Outlined.OpenInNew, label = "Chat") {
                            onOpenChat()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) ClaudeDark else Color.White,
        border = BorderStroke(1.dp, if (selected) Color.Transparent else ClaudeOutline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (label == "Preview") {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = if (selected) Color.White else ClaudeDark,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else ClaudeDark,
            )
        }
    }
}

@Composable
private fun IconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = ClaudeDark,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = ClaudeSurfaceVariant,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ClaudeDark,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = ClaudeDark,
            )
        }
    }
}
