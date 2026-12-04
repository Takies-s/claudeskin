package com.claudeskin.app.ui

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.claudeskin.app.data.Skill
import com.claudeskin.app.theme.ClaudeCream
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant

/**
 * Skills: reusable instruction packs the user writes once and toggles per chat.
 * Enabled skills are folded into the system prompt on every generation.
 */
@Composable
fun ClaudeSkillsScreen(
    skills: List<Skill>,
    onBack: () -> Unit,
    onAdd: (String, String) -> Unit,
    onRename: (String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String) -> Unit,
) {
    var dialog by remember { mutableStateOf<SkillDialog?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClaudeCream),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
            item {
                ClaudeScreenHeader(
                    title = "Skills",
                    onBack = onBack,
                    trailing = {
                        Surface(
                            shape = CircleShape,
                            color = ClaudeDark,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { dialog = SkillDialog.Create },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.size(5.dp))
                                Text(
                                    text = "New skill",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    },
                )
            }
            item {
                Text(
                    text = "Instruction packs that shape every reply while enabled. " +
                        "They travel with the app — nothing leaves this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClaudeMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (skills.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = ClaudeMuted,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = "No skills yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = ClaudeDark,
                            )
                            Text(
                                text = "Tap \"New skill\" to write your first one.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ClaudeMuted,
                            )
                        }
                    }
                }
            }
        items(skills, key = { it.id }) { skill ->
            SkillRow(
                skill = skill,
                onToggle = { onToggle(skill.id) },
                onEdit = { dialog = SkillDialog.Edit(skill) },
                onDelete = { onDelete(skill.id) },
            )
        }
    }

    when (val current = dialog) {
        SkillDialog.Create -> SkillDialogView(
            title = "New skill",
            initialName = "",
            initialBody = "",
            onConfirm = { name, body ->
                onAdd(name, body)
                dialog = null
            },
            onDismiss = { dialog = null },
        )

        is SkillDialog.Edit -> SkillDialogView(
            title = "Edit skill",
            initialName = current.skill.name,
            initialBody = current.skill.instructions,
            onConfirm = { name, body ->
                onRename(current.skill.id, name, body)
                dialog = null
            },
            onDismiss = { dialog = null },
        )

        null -> Unit
    }
}

private sealed interface SkillDialog {
    data object Create : SkillDialog
    data class Edit(val skill: Skill) : SkillDialog
}

@Composable
private fun SkillRow(
    skill: Skill,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ClaudeSurfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = ClaudeDark,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = skill.name,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = ClaudeDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (skill.enabled) "On" else "Off",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                    )
                }
                Switch(
                    checked = skill.enabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = ClaudeOrange,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = ClaudeOutline.copy(alpha = 0.55f),
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
            Text(
                text = skill.instructions,
                style = MaterialTheme.typography.bodySmall,
                color = ClaudeMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, end = 16.dp),
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit ${skill.name}",
                    tint = ClaudeMuted,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEdit)
                        .padding(6.dp),
                )
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete ${skill.name}",
                    tint = ClaudeMuted,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDelete)
                        .padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun SkillDialogView(
    title: String,
    initialName: String,
    initialBody: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var body by remember { mutableStateOf(initialBody) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClaudeCream,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = ClaudeDark,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                        cursorBrush = SolidColor(ClaudeOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        decorationBox = { inner ->
                            Box {
                                if (name.isEmpty()) {
                                    Text(
                                        text = "Name",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ClaudeMuted,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, ClaudeOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BasicTextField(
                        value = body,
                        onValueChange = { body = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ClaudeDark),
                        cursorBrush = SolidColor(ClaudeOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        decorationBox = { inner ->
                            Box {
                                if (body.isEmpty()) {
                                    Text(
                                        text = "Instructions the model should follow…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ClaudeMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && body.isNotBlank(),
                onClick = { onConfirm(name, body) },
            ) { Text(text = "Save", color = if (name.isNotBlank() && body.isNotBlank()) ClaudeOrange else ClaudeMuted) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "Cancel", color = ClaudeMuted) }
        },
    )
}
