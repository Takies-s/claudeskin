package com.claudeskin.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudePrimaryContainer
import com.claudeskin.app.theme.ClaudeSurfaceVariant

/** Shared cream bottom sheet with a centred drag handle. */
@Composable
fun ClaudeBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ClaudeCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(ClaudeOutline),
            )
        }
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/** Effort levels exposed by the model wheel, mapped to OpenRouter reasoning effort. */
enum class Effort(val label: String, val hint: String) {
    Low("Low", "Fastest replies"),
    Medium("Medium", "Balanced"),
    High("High", "Think longer"),
    Max("Max", "Deepest thinking"),
    ;

    /** The value OpenRouter expects for `reasoning.effort`. */
    val apiValue: String get() = name.lowercase()

    companion object {
        /** The app's default effort, matching the reference app's picker. */
        val Default = High
    }
}

/**
 * The composer's "+" menu, matching the redesigned app: camera, photos, files,
 * projects, connectors, skills and model.
 */
@Composable
fun ClaudePlusSheet(
    onDismiss: () -> Unit,
    onCamera: () -> Unit,
    onPhotos: () -> Unit,
    onFiles: () -> Unit,
    onProjects: () -> Unit,
    onConnectors: () -> Unit,
    onSkills: () -> Unit,
    onModel: () -> Unit,
    onUnavailable: (String) -> Unit,
) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        PlusSheetContent(
            onCamera = onCamera,
            onPhotos = onPhotos,
            onFiles = onFiles,
            onProjects = onProjects,
            onConnectors = onConnectors,
            onSkills = onSkills,
            onModel = onModel,
            onUnavailable = onUnavailable,
        )
    }
}

@Composable
fun PlusSheetContent(
    onCamera: () -> Unit,
    onPhotos: () -> Unit,
    onFiles: () -> Unit,
    onProjects: () -> Unit,
    onConnectors: () -> Unit,
    onSkills: () -> Unit,
    onModel: () -> Unit,
    onUnavailable: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Add to chat",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = ClaudeDark,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
        )
        PlusRow(Icons.Outlined.CameraAlt, "Camera", "Take a photo", onCamera)
        PlusRow(Icons.Outlined.Image, "Photos", "From your library", onPhotos)
        PlusRow(Icons.Outlined.PictureAsPdf, "Add files", "Text, Markdown or code files", onFiles)
        HorizontalDivider(color = ClaudeOutline, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        PlusRow(Icons.Outlined.FolderOpen, "Add to project", "Chat inside a project", onProjects)
        ResearchRow(
            onClick = {
                onUnavailable("Research needs Claude's web search, which this local app can't call.")
            },
        )
        PlusRow(Icons.Outlined.Extension, "Connectors", "GitHub, Drive & MCP", onConnectors)
        PlusRow(Icons.Outlined.Psychology, "Skills", "Instruction packs you can toggle", onSkills)
        PlusRow(Icons.Outlined.Memory, "Model", "Swap the model", onModel)
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ResearchRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(ClaudeSurfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.TravelExplore,
                contentDescription = null,
                tint = ClaudeDark,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Research",
                style = MaterialTheme.typography.bodyLarge,
                color = ClaudeDark,
            )
            Text(
                text = "Not in this local skin",
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
            )
        }
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = ClaudeOutline.copy(alpha = 0.55f),
            modifier = Modifier
                .size(width = 40.dp, height = 24.dp),
        ) {
            Box(contentAlignment = Alignment.CenterEnd) {
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
        }
    }
}

@Composable
private fun PlusRow(
    icon: ImageVector,
    label: String,
    hint: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(ClaudeSurfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ClaudeDark,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = ClaudeDark,
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = ClaudeMuted,
            )
        }
    }
}

/** Long-press on the model chip opens the effort wheel. */
@Composable
fun ClaudeEffortSheet(
    effort: Effort,
    onSelect: (Effort) -> Unit,
    onDismiss: () -> Unit,
    supportedEfforts: List<String> = emptyList(),
) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        EffortSheetContent(effort = effort, onSelect = onSelect, supportedEfforts = supportedEfforts)
    }
}

@Composable
fun EffortSheetContent(
    effort: Effort,
    onSelect: (Effort) -> Unit,
    supportedEfforts: List<String> = emptyList(),
) {
    val options = remember(supportedEfforts) {
        if (supportedEfforts.isEmpty()) {
            Effort.entries
        } else {
            Effort.entries.filter { option ->
                supportedEfforts.any { it.equals(option.apiValue, ignoreCase = true) }
            }
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = ClaudeDark,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Effort",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ClaudeDark,
            )
        }
        Text(
            text = "Higher effort lets Claude think for longer before answering.",
            style = MaterialTheme.typography.bodySmall,
            color = ClaudeMuted,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (option == effort) ClaudePrimaryContainer else Color.White,
                    border = BorderStroke(1.dp, if (option == effort) Color.Transparent else ClaudeOutline),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(option) },
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            ),
                            color = ClaudeDark,
                        )
                        Text(
                            text = option.hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = ClaudeMuted,
                            fontSize = 10.sp,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
    }
}
