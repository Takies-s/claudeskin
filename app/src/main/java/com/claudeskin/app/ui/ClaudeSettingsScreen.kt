package com.claudeskin.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeSurfaceVariant

@Composable
fun ClaudeSettingsScreen(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    models: List<OpenRouterModel>,
    selectedModelId: String,
    onRefreshModels: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onBack: () -> Unit,
) {
    val selectedModel = models.firstOrNull { it.id == selectedModelId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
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
                        imageVector = Icons.Filled.ArrowBack,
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
            text = "OpenRouter",
            style = MaterialTheme.typography.titleMedium,
            color = ClaudeDark,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Text(
            text = "This skin talks to OpenRouter with your own API key. The key is stored only on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = ClaudeMuted,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        TextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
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
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = {
                Text(
                    text = "sk-or-...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ClaudeMuted,
                )
            },
            label = { Text(text = "API key") },
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = "Create a key at openrouter.ai/keys",
            style = MaterialTheme.typography.labelSmall,
            color = ClaudeMuted,
        )

        Spacer(modifier = Modifier.size(12.dp))

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (apiKey.isBlank()) ClaudeSurfaceVariant else ClaudeOrange,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable(enabled = apiKey.isNotBlank(), onClick = onRefreshModels),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (apiKey.isBlank()) "Paste a key first" else "Load models",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (apiKey.isBlank()) ClaudeMuted else Color.White,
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
                        text = "Search all ${models.size.coerceAtLeast(0)} OpenRouter models",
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

        Spacer(modifier = Modifier.size(28.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ClaudeSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Skin only",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClaudeDark,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = "Chats, drawer, model picker and the composer are rebuilt in Compose. Projects, Code, Artifacts, Dispatch, Cowork, voice mode and attachments are visual-only.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClaudeMuted,
                )
            }
        }
    }
}
