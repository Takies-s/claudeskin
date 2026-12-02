package com.claudeskin.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.ChatMessage
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.theme.ClaudeBubbleUser
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeSurfaceVariant
import com.claudeskin.app.theme.assistantTextStyle

private val ChatHorizontalPadding = 16.dp

@Composable
fun ClaudeChatScreen(
    messages: List<ChatMessage>,
    generating: Boolean,
    input: String,
    onInputChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    selectedModel: OpenRouterModel?,
    onModelClick: () -> Unit,
    needsApiKey: Boolean,
    onOpenSettings: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            if (generating) {
                listState.scrollToItem(messages.lastIndex)
            } else {
                listState.animateScrollToItem(messages.lastIndex)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream)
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
                    onOpenSettings = onOpenSettings,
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
                    val pending = message.role == "assistant" &&
                        message.content.isBlank() &&
                        generating &&
                        message.id == messages.lastOrNull()?.id
                    when {
                        pending -> TypingIndicator()
                        message.role == "assistant" && message.content.isBlank() -> Unit
                        else -> MessageBubble(message = message)
                    }
                }
            }
        }

        ClaudeComposer(
            value = input,
            onValueChange = onInputChange,
            generating = generating,
            onSend = onSend,
            onStop = onStop,
            selectedModel = selectedModel,
            onModelClick = onModelClick,
            onAddClick = { onNotice("Attachments aren't included in this skin build.") },
            onMicClick = { onNotice("Voice mode isn't included in this skin build.") },
        )

        Text(
            text = "Claude can make mistakes. Please double-check responses.",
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

@Composable
fun MessageBubble(message: ChatMessage) {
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
                        shape = RoundedCornerShape(24.dp),
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ClaudeDark,
                    textAlign = TextAlign.Start,
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            MarkdownMessage(content = message.content)
        }
    }
}

@Composable
fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "thinking")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(0),
        ),
        label = "thinkingPulse",
    )
    ClaudeStarburst(
        modifier = Modifier
            .size(22.dp)
            .alpha(pulse),
    )
}

private fun greeting(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when {
        hour in 5..11 -> "Good morning"
        hour in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
fun ClaudeEmptyState(
    needsApiKey: Boolean,
    onOpenSettings: () -> Unit,
) {
    val compact = LocalConfiguration.current.screenWidthDp < 360
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (compact) 24.dp else 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ClaudeStarburst(modifier = Modifier.size(if (compact) 34.dp else 38.dp))
        Spacer(modifier = Modifier.size(18.dp))
        Text(
            text = greeting(),
            style = TextStyle(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Normal,
                fontSize = if (compact) 25.sp else 28.sp,
                lineHeight = if (compact) 32.sp else 36.sp,
                color = ClaudeDark,
            ),
            textAlign = TextAlign.Center,
        )
        if (needsApiKey) {
            Spacer(modifier = Modifier.size(22.dp))
            Surface(
                shape = CircleShape,
                color = ClaudeSurfaceVariant,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenSettings),
            ) {
                Text(
                    text = "Connect OpenRouter",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeDark,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                )
            }
        }
    }
}

@Composable
fun ClaudeComposer(
    value: String,
    onValueChange: (String) -> Unit,
    generating: Boolean,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    selectedModel: OpenRouterModel?,
    onModelClick: () -> Unit,
    onAddClick: () -> Unit,
    onMicClick: () -> Unit,
) {
    val canSend = value.trim().isNotEmpty() && !generating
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
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 28.dp, max = 150.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = ClaudeDark),
                cursorBrush = SolidColor(ClaudeOrange),
                maxLines = 6,
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "Chat with Claude",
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
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add content",
                            tint = ClaudeDark,
                            modifier = Modifier.size(if (compact) 19.dp else 21.dp),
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
                        .clickable(onClick = onModelClick),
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
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Voice input",
                            tint = ClaudeDark,
                            modifier = Modifier.size(if (compact) 18.dp else 19.dp),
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
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = "Send message",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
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
