package com.claudeskin.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaudeModelSheet(
    visible: Boolean,
    models: List<OpenRouterModel>,
    selectedModelId: String,
    onSelect: (String) -> Unit,
    onRefreshModels: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    var query by remember { mutableStateOf("") }
    val filtered = remember(models, query) {
        if (query.isBlank()) {
            models
        } else {
            models.filter { model ->
                model.name.contains(query, ignoreCase = true) ||
                    model.id.contains(query, ignoreCase = true) ||
                    model.provider.contains(query, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ClaudeCream,
        shape = RoundedCornerShape(28.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Select model",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                        ),
                        textAlign = TextAlign.Center,
                        color = ClaudeDark,
                    )
                    Text(
                        text = "${filtered.size} of ${models.size} models",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                        textAlign = TextAlign.Center,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = ClaudeDark,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .padding(8.dp),
                )
            }
            Spacer(modifier = Modifier.size(12.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ClaudeOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = ClaudeMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                        cursorBrush = SolidColor(ClaudeOrange),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search models",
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

            Spacer(modifier = Modifier.size(8.dp))

            if (models.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No models loaded yet. Check your OpenRouter key and connection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClaudeMuted,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.size(16.dp))
                        Surface(
                            shape = CircleShape,
                            color = ClaudeOrange,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onRefreshModels),
                        ) {
                            Text(
                                text = "Load models",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(filtered, key = { it.id }) { model ->
                        ModelSheetRow(
                            model = model,
                            selected = model.id == selectedModelId,
                            onClick = { onSelect(model.id) },
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .background(color = ClaudeOutline.copy(alpha = 0.55f))
                                .height(1.dp),
                        )
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "No models match \"$query\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClaudeMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModelSheetRow(
    model: OpenRouterModel,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ClaudeSurfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = model.name,
                style = MaterialTheme.typography.bodyLarge,
                color = ClaudeDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = buildString {
                    append(model.provider)
                    model.contextLength?.takeIf { it > 0 }?.let {
                        append(" · ")
                        append(if (it >= 1_000_000) "${it / 1_000_000}M" else "${it / 1000}K")
                        append(" ctx")
                    }
                    if (model.supportsImages) append(" · images")
                    if (model.isFree) append(" · Free")
                },
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected model",
                tint = ClaudeOrange,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
