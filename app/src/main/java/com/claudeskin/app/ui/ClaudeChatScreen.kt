package com.claudeskin.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import com.claudeskin.app.theme.ClaudeSerif
import com.claudeskin.app.theme.ClaudeMono
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.claudeskin.app.data.Attachment
import com.claudeskin.app.data.ChatMessage
import com.claudeskin.app.data.MediaStore
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.theme.ClaudeBubbleUser
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudePrimaryContainer
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant
import com.claudeskin.app.theme.assistantTextStyle
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ChatHorizontalPadding = 16.dp

@Composable
fun ClaudeChatScreen(
    messages: List<ChatMessage>,
    generating: Boolean,
    input: String,
    pendingAttachments: List<Attachment>,
    onInputChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onRetry: (String) -> Unit,
    selectedModel: OpenRouterModel?,
    onModelClick: () -> Unit,
    needsApiKey: Boolean,
    onOpenSettings: () -> Unit,
    onNotice: (String) -> Unit,
    onUseMaxEffort: () -> Unit = {},
    onDismissMaxNudge: () -> Unit = {},
    maxNudgeVisible: Boolean = false,
    maxNudgeModelName: String? = null,
    onOpenPlus: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onModelLongPress: () -> Unit = {},
    activeProjectName: String? = null,
    activeSession: String? = null,
    onLeaveSession: () -> Unit = {},
returning: Boolean = false,
    effortLabel: String? = null,
    greetingName: String = "",
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val inputFocus = remember { androidx.compose.ui.focus.FocusRequester() }

    var voiceOpen by remember { mutableStateOf(false) }
    var showImage by remember { mutableStateOf<Attachment?>(null) }
    var showArtifact by remember { mutableStateOf<com.claudeskin.app.data.ArtifactContent?>(null) }

    val micPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) voiceOpen = true
        else onNotice("Microphone access is needed for voice input.")
    }

    fun startVoice() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) voiceOpen = true else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    // Whether the reader is parked at the bottom of the conversation.
    val atBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
            last.index >= info.totalItemsCount - 1 &&
                last.offset + last.size <= info.viewportEndOffset + 160
        }
    }

    // One rule: a message the user just sent always scrolls, and the streaming
    // reply follows token-by-token only while the reader stays at the bottom.
    // Someone reading an earlier answer is never yanked back down.
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isEmpty()) return@LaunchedEffect
        val sentByMe = messages.lastOrNull()?.role == "user"
        if (!sentByMe && !atBottom) return@LaunchedEffect
        listState.scrollToItem(messages.lastIndex, scrollOffset = 100_000)
    }

    Box(modifier = Modifier.fillMaxSize().background(ClaudeCream)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    ClaudeEmptyState(
                        needsApiKey = needsApiKey,
                        hasModel = selectedModel != null,
                        onOpenSettings = onOpenSettings,
modelName = listOfNotNull(
                            shortModelName(selectedModel).takeIf { selectedModel != null },
                            effortLabel,
                        ).joinToString(" ").takeIf { it.isNotBlank() },
                        onModelClick = onModelClick,
                        onChatWithClaude = { runCatching { inputFocus.requestFocus() } },
                        returning = returning,
                        greetingName = greetingName,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = ChatHorizontalPadding,
                        end = ChatHorizontalPadding,
                        top = 8.dp,
                        bottom = 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(messages, key = { it.id }) { message ->
                        val isLast = message.id == messages.lastOrNull()?.id
                        val pending = message.role == "assistant" &&
                            message.content.isBlank() &&
                            !message.isError &&
                            generating &&
                            isLast
                        // Placement is intentionally not animated: the streaming
                        // reply grows every token, and a placement spring under a
                        // per-token scroll reads as the whole screen flashing.
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = ClaudeMotion.effects(),
                                placementSpec = null,
                                fadeOutSpec = ClaudeMotion.fastEffects(),
                            ),
                        ) {
                            when {
                                pending -> TypingIndicator()
                                message.role == "assistant" && message.content.isBlank() && !message.isError -> Unit
                                else -> MessageBubble(
                                    message = message,
                                    streaming = generating && isLast && message.role == "assistant",
                                    onRetry = onRetry,
                                    onChooseModel = onModelClick,
                                    onImageClick = { showImage = it },
                                    onOpenArtifact = { showArtifact = it },
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !atBottom && messages.isNotEmpty(),
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(120)),
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    listState.animateScrollToItem(messages.lastIndex, scrollOffset = 100_000)
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = null,
                                tint = ClaudeDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "Jump to latest",
                                style = MaterialTheme.typography.labelLarge,
                                color = ClaudeDark,
                            )
                        }
                    }
                }
            }

            if (activeSession != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(shape = CircleShape, color = ClaudeSurfaceVariant) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Terminal,
                                contentDescription = null,
                                tint = ClaudeDark,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = activeSession,
                                style = MaterialTheme.typography.labelSmall,
                                color = ClaudeDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 220.dp),
                            )
                        }
                    }
                    Text(
                        text = "Leave",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onLeaveSession)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }

            ClaudeMaxNudge(
                visible = maxNudgeVisible,
                modelName = maxNudgeModelName.orEmpty(),
                onUseMax = onUseMaxEffort,
                onDismiss = onDismissMaxNudge,
            )

            ClaudeComposer(
                value = input,
                onValueChange = onInputChange,
                generating = generating,
                attachments = pendingAttachments,
                onSend = onSend,
                onStop = onStop,
                selectedModel = selectedModel,
                onModelClick = onModelClick,
                onAddClick = onOpenPlus,
                onModelLongPress = onModelLongPress,
                onRemoveAttachment = onRemoveAttachment,
                onMicClick = { startVoice() },
activeProjectName = activeProjectName,
                replying = messages.isNotEmpty(),
                inputFocus = inputFocus,
            )

            Text(
                text = "Claude is AI and can make mistakes.",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 8.dp),
            )
        }
    }

    if (voiceOpen) {
        ClaudeVoiceSheet(
            onDismiss = { voiceOpen = false },
            onUseText = { text ->
                voiceOpen = false
                val merged = if (input.isBlank()) text else "$input $text"
                onInputChange(merged)
            },
        )
    }

    showImage?.let { attachment ->
        ImageViewerDialog(
            attachment = attachment,
            onDismiss = { showImage = null },
        )
    }

    showArtifact?.let { snippet ->
        ArtifactViewer(
            content = snippet,
            onDismiss = { showArtifact = null },
        )
    }
}

/** The copy affordance Claude puts under every finished reply. */
@Composable
private fun CopyReplyChip(content: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(2000)
            copied = false
        }
    }
    Row {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .clip(CircleShape)
                .clickable {
                    clipboard.setText(AnnotatedString(content))
                    copied = true
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = ClaudeMuted,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = if (copied) "Copied" else "Copy",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                )
            }
        }
    }
}

@Composable
private fun ArtifactChip(
    snippet: com.claudeskin.app.data.ArtifactContent,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (snippet.isPreviewable) Icons.Outlined.Visibility else Icons.Outlined.Code,
                contentDescription = null,
                tint = ClaudeDark,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = snippet.title,
                style = MaterialTheme.typography.labelMedium,
                color = ClaudeDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 190.dp),
            )
        }
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    streaming: Boolean = false,
    onRetry: (String) -> Unit = {},
    onChooseModel: () -> Unit = {},
    onImageClick: (Attachment) -> Unit = {},
    onOpenArtifact: (com.claudeskin.app.data.ArtifactContent) -> Unit = {},
) {
    if (message.role == "user") {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .background(
                        color = ClaudeBubbleUser,
                        shape = RoundedCornerShape(26.dp),
                    )
                    .padding(
                        horizontal = if (message.content.isBlank()) 6.dp else 16.dp,
                        vertical = if (message.content.isBlank()) 6.dp else 12.dp,
                    ),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    if (message.attachments.isNotEmpty()) {
                        UserImageGrid(
                            attachments = message.attachments,
                            onClick = onImageClick,
                        )
                    }
                    if (message.content.isNotBlank()) {
                        if (message.attachments.isNotEmpty()) Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ClaudeDark,
                            textAlign = TextAlign.Start,
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            if (message.content.isNotBlank()) {
                MarkdownMessage(content = message.content)
            }
            if (!streaming && !message.isError && message.content.isNotBlank()) {
                CopyReplyChip(content = message.content)
            }
            if (!streaming) {
                val snippets = remember(message.content) {
                    com.claudeskin.app.data.snippetsOf(message.content)
                }
                if (snippets.isNotEmpty()) {
                    Spacer(modifier = Modifier.size(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        snippets.forEach { snippet ->
                            ArtifactChip(snippet = snippet, onClick = { onOpenArtifact(snippet) })
                        }
                    }
                }
            }
            if (streaming && message.content.isNotBlank()) {
                Spacer(modifier = Modifier.size(6.dp))
                StreamingMark()
            }
            if (message.isError) {
                if (message.content.isNotBlank()) {
                    Spacer(modifier = Modifier.size(10.dp))
                }
                ErrorReply(
                    message = message,
                    onRetry = onRetry,
                    onChooseModel = onChooseModel,
                )
            }
        }
    }
}

@Composable
private fun UserImageGrid(
    attachments: List<Attachment>,
    onClick: (Attachment) -> Unit,
) {
    val visible = attachments.take(4)
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.End,
    ) {
        visible.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { attachment ->
                    AttachmentThumbnail(
                        attachment = attachment,
                        size = if (visible.size == 1) 220.dp else 132.dp,
                        onClick = { onClick(attachment) },
                    )
                }
            }
        }
    }
}

@Composable
fun AttachmentThumbnail(
    attachment: Attachment,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var bitmap by remember(attachment.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(attachment.id) {
        bitmap = withContext(Dispatchers.IO) {
            val file = MediaStore.file(context, attachment)
            if (!file.exists()) return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 512 || bounds.outHeight / (sample * 2) >= 512) {
                sample *= 2
            }
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(ClaudeSurfaceVariant)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = "Attached image",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ImageViewerDialog(attachment: Attachment, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            AttachmentThumbnail(
                attachment = attachment,
                size = 420.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Small rotating starburst shown under text while tokens are arriving. */
@Composable
fun StreamingMark() {
    val transition = rememberInfiniteTransition(label = "streaming")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
        ),
        label = "streamingRotation",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "streamingPulse",
    )
    ClaudeStarburst(
        modifier = Modifier
            .size(15.dp)
            .graphicsLayer {
                rotationZ = rotation
                alpha = pulse
            },
    )
}

@Composable
fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "thinking")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
        ),
        label = "thinkingRotation",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "thinkingPulse",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            ClaudeStarburst(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        rotationZ = rotation
                        alpha = pulse
                    },
            )
        }
        Spacer(modifier = Modifier.size(10.dp))
        Text(
            text = "Thinking…",
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
        )
    }
}

/**
 * The "shout out": when the selected model can think at Max but the user is on
 * its default, nudge them to switch. Dismissible per model.
 */
@Composable
private fun ClaudeMaxNudge(
    visible: Boolean,
    modelName: String,
    onUseMax: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ClaudePrimaryContainer,
        border = BorderStroke(1.dp, ClaudeOrange.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = ClaudeOrange,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = if (modelName.isBlank()) {
                    "Max thinking is available for this model"
                } else {
                    "Max thinking is available for $modelName"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ClaudeDark,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Surface(
                shape = CircleShape,
                color = ClaudeDark,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onUseMax),
            ) {
                Text(
                    text = "Use Max",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Spacer(modifier = Modifier.size(4.dp))
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Dismiss",
                tint = ClaudeMuted,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(6.dp),
            )
        }
    }
}

@Composable
private fun ErrorReply(
    message: ChatMessage,
    onRetry: (String) -> Unit,
    onChooseModel: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFBF1EC),
        border = BorderStroke(1.dp, ClaudeOrange.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = ClaudeOrange,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Couldn't reach the model",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    ),
                    color = ClaudeDark,
                )
            }

            if (!message.errorCode.isNullOrBlank()) {
                Spacer(modifier = Modifier.size(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, ClaudeOrange.copy(alpha = 0.22f)),
                ) {
                    Text(
                        text = message.errorCode,
                        style = TextStyle(
                            fontFamily = ClaudeMono,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = ClaudeDark,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }

            if (!message.errorDetail.isNullOrBlank()) {
                Spacer(modifier = Modifier.size(9.dp))
                Text(
                    text = message.errorDetail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClaudeMuted,
                )
            }

            Spacer(modifier = Modifier.size(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = ClaudeDark,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onRetry(message.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
                Spacer(modifier = Modifier.size(14.dp))
                Text(
                    text = "Change model",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeDark,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onChooseModel)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun ClaudeEmptyState(
    needsApiKey: Boolean,
    hasModel: Boolean,
    onOpenSettings: () -> Unit,
    modelName: String? = null,
    onModelClick: () -> Unit = {},
    onChatWithClaude: () -> Unit = {},
    returning: Boolean = false,
    greetingName: String = "",
) {
    val compact = LocalConfiguration.current.screenWidthDp < 360
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (compact) 24.dp else 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ClaudeEmptyArt(
            modifier = Modifier
                .fillMaxWidth(if (compact) 0.66f else 0.74f)
                .height(if (compact) 158.dp else 186.dp),
        )
        Spacer(modifier = Modifier.size(if (compact) 10.dp else 14.dp))
        Text(
text = buildAnnotatedString {
                append(if (returning) "Welcome back" else "Welcome")
                if (greetingName.isNotBlank()) {
                    append(", ")
                    withStyle(
                        SpanStyle(
                            fontStyle = FontStyle.Italic,
                            fontFamily = ClaudeSerif,
                        ),
                    ) {
                        append(greetingName)
                    }
                }
            },
            style = TextStyle(
                fontFamily = ClaudeSerif,
                fontWeight = FontWeight.Normal,
                fontSize = if (compact) 26.sp else 29.sp,
                lineHeight = if (compact) 32.sp else 36.sp,
                letterSpacing = (-0.5).sp,
                color = ClaudeDark,
            ),
            textAlign = TextAlign.Center,
        )
        if (needsApiKey || !hasModel) {
            Spacer(modifier = Modifier.size(22.dp))
            Surface(
                shape = CircleShape,
                color = ClaudeSurfaceVariant,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenSettings),
            ) {
                Text(
                    text = if (needsApiKey) "Add an API key" else "Choose a model",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeDark,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                )
            }
        } else {
            Spacer(modifier = Modifier.size(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = ClaudeSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onChatWithClaude),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 18.dp, top = 11.dp, bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = ClaudeIcons.Plus,
                            contentDescription = null,
                            tint = ClaudeDark,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Chat with Claude",
                            style = MaterialTheme.typography.labelLarge,
                            color = ClaudeDark,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = ClaudeSurfaceVariant,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onModelClick),
                ) {
                    Text(
                        text = modelName ?: "Claude",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClaudeDark,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ClaudeComposer(
    value: String,
    onValueChange: (String) -> Unit,
    generating: Boolean,
    attachments: List<Attachment>,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    selectedModel: OpenRouterModel?,
    onModelClick: () -> Unit,
    onAddClick: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onMicClick: () -> Unit,
    onModelLongPress: () -> Unit = {},
activeSession: String? = null,
    onLeaveSession: () -> Unit = {},
    activeProjectName: String? = null,
    replying: Boolean = false,
    inputFocus: androidx.compose.ui.focus.FocusRequester? = null,
) {
    val canSend = (value.trim().isNotEmpty() || attachments.isNotEmpty()) && !generating
    val compact = LocalConfiguration.current.screenWidthDp < 360
    val controlSize = if (compact) 38.dp else 42.dp
    val sendSize = if (compact) 42.dp else 46.dp
    val modelMaxWidth = if (compact) 104.dp else 190.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 8.dp),
        ) {
            if (attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    attachments.forEach { attachment ->
                        Box {
                            AttachmentThumbnail(
                                attachment = attachment,
                                size = 56.dp,
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(ClaudeDark.copy(alpha = 0.72f))
                                    .clickable { onRemoveAttachment(attachment.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove image",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                }
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 28.dp, max = 150.dp)
                    .then(if (inputFocus != null) Modifier.focusRequester(inputFocus) else Modifier),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = ClaudeDark),
                cursorBrush = SolidColor(ClaudeOrange),
                maxLines = 6,
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = when {
                                    attachments.isNotEmpty() -> "Add a message"
                                    replying -> "Reply to Claude"
                                    !activeProjectName.isNullOrBlank() -> "Chat with Claude in $activeProjectName…"
                                    else -> "Chat with Claude…"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = ClaudeMuted,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            Spacer(modifier = Modifier.size(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = ClaudeSurfaceVariant,
                    modifier = Modifier
                        .size(controlSize)
                        .clip(CircleShape)
                        .clickable(onClick = onAddClick),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ClaudeIcons.Plus,
                            contentDescription = "Attach image",
                            tint = ClaudeDark,
                            modifier = Modifier.size(if (compact) 20.dp else 22.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.size(8.dp))

                Surface(
                    shape = CircleShape,
                    color = ClaudeSurfaceVariant,
                    modifier = Modifier
                        .height(controlSize)
                        .widthIn(max = modelMaxWidth)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = onModelClick,
                            onLongClick = onModelLongPress,
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = if (compact) 12.dp else 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = shortModelName(selectedModel),
                            style = MaterialTheme.typography.labelLarge,
                            color = ClaudeDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.size(8.dp))
                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = CircleShape,
                    color = ClaudeSurfaceVariant,
                    modifier = Modifier
                        .size(controlSize)
                        .clip(CircleShape)
                        .clickable(onClick = onMicClick),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ClaudeIcons.Mic,
                            contentDescription = "Voice input",
                            tint = ClaudeDark,
                            modifier = Modifier.size(if (compact) 20.dp else 21.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.size(6.dp))

                Surface(
                    shape = CircleShape,
                    color = when {
                        generating -> ClaudeDark
                        canSend -> ClaudeOrange
                        else -> ClaudeDark
                    },
                    modifier = Modifier
                        .size(sendSize)
                        .clip(CircleShape)
                        .clickable(enabled = generating || canSend || value.isBlank()) {
                            when {
                                generating -> onStop()
                                canSend -> onSend(value.trim())
                                else -> onMicClick()
                            }
                        },
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            generating -> {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White),
                                )
                            }
                            canSend -> {
                                Icon(
                                    imageVector = ClaudeIcons.ArrowUp,
                                    contentDescription = "Send message",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = "Voice mode",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun shortModelName(model: OpenRouterModel?): String {
    if (model == null) return "Claude"
    val raw = model.name.ifBlank { model.id.substringAfterLast('/') }
    val afterProvider = raw.substringAfter(": ", raw)
    return afterProvider
        .removePrefix("Claude ")
        .removePrefix("Claude")
        .trim()
        .ifBlank { "Claude" }
}
