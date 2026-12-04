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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.data.Provider
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

@Composable
fun ClaudeSettingsScreen(
    provider: Provider,
    apiKey: String,
    userName: String,
    onUserNameChange: (String) -> Unit,
    baseUrl: String,
    onProviderChange: (Provider) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    models: List<OpenRouterModel>,
    selectedModelId: String,
    onRefreshModels: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onBack: () -> Unit,
    responseSerif: Boolean = true,
    onResponseFontChange: (Boolean) -> Unit = {},
    systemPrompt: String = "",
    onSystemPromptChange: (String) -> Unit = {},
    onSystemPromptReset: () -> Unit = {},
) {
    val selectedModel = models.firstOrNull { it.id == selectedModelId }
    val context = androidx.compose.ui.platform.LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    var draft by remember { mutableStateOf(apiKey) }
    var urlDraft by remember { mutableStateOf(baseUrl) }
    var promptDraft by remember { mutableStateOf(systemPrompt) }
    var revealed by remember { mutableStateOf(false) }
    var savedAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(apiKey) {
        if (apiKey != draft) draft = apiKey
    }
    LaunchedEffect(baseUrl) {
        if (baseUrl != urlDraft) urlDraft = baseUrl
    }
    LaunchedEffect(systemPrompt) {
        if (systemPrompt != promptDraft) promptDraft = systemPrompt
    }

    fun save() {
        if (draft.trim() != apiKey) {
            onApiKeyChange(draft.trim())
            savedAt = System.currentTimeMillis()
        }
        if (urlDraft.trim() != baseUrl) onBaseUrlChange(urlDraft.trim())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = ClaudeDark,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = ClaudeDark,
                modifier = Modifier.padding(start = 12.dp),
            )
        }

        Spacer(modifier = Modifier.size(20.dp))

        Text(
            text = "Response font",
            style = MaterialTheme.typography.titleMedium,
            color = ClaudeDark,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(true to "Serif", false to "Sans").forEach { (serif, label) ->
                val selected = responseSerif == serif
                Surface(
                    shape = CircleShape,
                    color = if (selected) ClaudeDark else Color.White,
                    border = if (selected) null else BorderStroke(1.dp, ClaudeOutline),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onResponseFontChange(serif) },
                ) {
                    Text(
                        text = label,
                        style = if (serif) {
                            com.claudeskin.app.theme.assistantTextStyle().copy(
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                            )
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = if (selected) Color.White else ClaudeDark,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Text(
            text = "How Claude's replies are set. Interface text always uses the sans face.",
            style = MaterialTheme.typography.labelSmall,
            color = ClaudeMuted,
            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
        )

        Text(
            text = "System prompt",
            style = MaterialTheme.typography.titleMedium,
            color = ClaudeDark,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, ClaudeOutline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            BasicTextField(
                value = promptDraft,
                onValueChange = { promptDraft = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                cursorBrush = SolidColor(ClaudeOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .padding(12.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Sent with every message. Code sessions add their own on top.",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Reset",
                style = MaterialTheme.typography.labelLarge,
                color = if (promptDraft.trim() != ClaudeViewModel.DEFAULT_SYSTEM_PROMPT) ClaudeOrange else ClaudeMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        promptDraft = ClaudeViewModel.DEFAULT_SYSTEM_PROMPT
                        onSystemPromptReset()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Text(
                text = "Save",
                style = MaterialTheme.typography.labelLarge,
                color = if (promptDraft.trim() != systemPrompt) ClaudeOrange else ClaudeMuted,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        onSystemPromptChange(promptDraft.trim())
                        savedAt = System.currentTimeMillis()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        Text(
            text = "Provider",
            style = MaterialTheme.typography.titleMedium,
            color = ClaudeDark,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 16.dp),
        ) {
            items(Provider.entries, key = { it.id }) { entry ->
                ProviderChip(
                    label = entry.label,
                    selected = entry == provider,
                    onClick = { onProviderChange(entry) },
                )
            }
        }

        Spacer(modifier = Modifier.size(12.dp))

        Text(
            text = provider.blurb,
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        TextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedIndicatorColor = ClaudeOrange,
                unfocusedIndicatorColor = ClaudeOutline,
                cursorColor = ClaudeOrange,
                focusedTextColor = ClaudeDark,
                unfocusedTextColor = ClaudeDark,
                focusedLabelColor = ClaudeMuted,
                unfocusedLabelColor = ClaudeMuted,
                focusedPlaceholderColor = ClaudeMuted,
                unfocusedPlaceholderColor = ClaudeMuted,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { save() }),
            visualTransformation = if (revealed) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { revealed = !revealed },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (revealed) "Hide key" else "Show key",
                        tint = ClaudeMuted,
                        modifier = Modifier.size(19.dp),
                    )
                }
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = {
                Text(
                    text = if (provider.requiresKey) {
                        provider.keyPrefix.ifBlank { "Paste your key" }
                    } else {
                        "Not needed for this provider"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = ClaudeMuted,
                )
            },
            label = { Text(text = "API key") },
        )
        Spacer(modifier = Modifier.size(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (provider.requiresKey) "Create a key at ${provider.keyUrl}" else "No key required",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
                modifier = Modifier.weight(1f),
            )
            if (draft.trim() != apiKey) {
                Text(
                    text = "Save key",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { save() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            } else if (savedAt > 0) {
                Text(
                    text = "Saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                )
            }
        }

        if (provider.allowsCustomBaseUrl) {
            Spacer(modifier = Modifier.size(16.dp))
            TextField(
                value = urlDraft,
                onValueChange = { urlDraft = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedIndicatorColor = ClaudeOrange,
                    unfocusedIndicatorColor = ClaudeOutline,
                    cursorColor = ClaudeOrange,
                    focusedTextColor = ClaudeDark,
                    unfocusedTextColor = ClaudeDark,
                    focusedLabelColor = ClaudeMuted,
                    unfocusedLabelColor = ClaudeMuted,
                    focusedPlaceholderColor = ClaudeMuted,
                    unfocusedPlaceholderColor = ClaudeMuted,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { save() }),
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = {
                    Text(
                        text = provider.suggestedBaseUrl().ifBlank { "http://host:port/v1" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = ClaudeMuted,
                    )
                },
                label = { Text(text = "Server URL (ends in /v1)") },
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = "On a real network this is your machine's LAN address, not localhost.",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
            )
        }

        Spacer(modifier = Modifier.size(16.dp))
        TextField(
            value = userName,
            onValueChange = onUserNameChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedIndicatorColor = ClaudeOrange,
                unfocusedIndicatorColor = ClaudeOutline,
                cursorColor = ClaudeOrange,
                focusedTextColor = ClaudeDark,
                unfocusedTextColor = ClaudeDark,
                focusedLabelColor = ClaudeMuted,
                unfocusedLabelColor = ClaudeMuted,
                focusedPlaceholderColor = ClaudeMuted,
                unfocusedPlaceholderColor = ClaudeMuted,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = {
                Text(
                    text = "Optional",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ClaudeMuted,
                )
            },
            label = { Text(text = "Your name") },
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = "The empty state greets you by name, like the real app.",
            style = MaterialTheme.typography.labelSmall,
            color = ClaudeMuted,
        )

        Spacer(modifier = Modifier.size(16.dp))

        val canLoad = apiKey.isNotBlank() || !provider.requiresKey
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (canLoad) ClaudeOrange else ClaudeSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable(enabled = canLoad, onClick = onRefreshModels),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (canLoad) "Reload models" else "Save a key first",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canLoad) Color.White else ClaudeMuted,
                )
                if (models.isNotEmpty()) {
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "${models.size} loaded",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(28.dp))

        Text(
            text = "Default model",
            style = MaterialTheme.typography.titleMedium,
            color = ClaudeDark,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, ClaudeOutline),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenModelPicker),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedModel?.name ?: selectedModelId.ifBlank { "Choose a model" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = ClaudeDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            models.isEmpty() -> "No catalog loaded"
                            provider.isOpenRouter -> "${models.size} ${provider.label} models · ${models.count { it.isFree }} free"
                            else -> "Search ${models.size} ${provider.label} models"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ClaudeMuted,
                )
            }
        }

        if (provider.isOpenRouter) {
            Spacer(modifier = Modifier.size(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ClaudeSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Paid models spend your OpenRouter credits. Only models marked Free cost nothing, and free models are rate-limited.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Spacer(modifier = Modifier.size(28.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ClaudeSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "About this build",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeDark,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = "ClaudeSkin ${versionName.ifBlank { "1.8" }} — a Compose rebuild of Claude's mobile skin. Chats, images, voice input, projects, artifacts and code sessions live on this device; replies stream from whichever provider and model you choose, with your own key.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClaudeMuted,
                )
            }
        }
    }
}

@Composable
private fun ProviderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) ClaudeOrange else Color.White,
        border = if (selected) null else BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else ClaudeDark,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
