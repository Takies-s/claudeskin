package com.claudeskin.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudePrimaryContainer
import com.claudeskin.app.theme.ClaudeSurfaceVariant

/** The four top-level destinations of the redesigned Claude app. */
enum class Tab(val label: String, val icon: ImageVector) {
    Chat("Chat", Icons.Outlined.ChatBubbleOutline),
    Projects("Projects", Icons.Outlined.FolderOpen),
    Code("Code", Icons.Outlined.Code),
    Artifacts("Artifacts", Icons.Outlined.Widgets),
}

/**
 * Material 3 Expressive "short" navigation bar: a floating pill that sits
 * directly under the composer. Tapping switches tabs, long-pressing one opens
 * the recent items for that section.
 */
@Composable
fun ClaudeTabBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    onLongPress: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(60.dp),
        shape = RoundedCornerShape(30.dp),
        color = Color(0xFFFCFBF8),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                TabItem(
                    tab = tab,
                    selected = tab == selected,
                    onSelect = { onSelect(tab) },
                    onLongPress = { onLongPress(tab) },
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: Tab,
    selected: Boolean,
    onSelect: () -> Unit,
    onLongPress: () -> Unit,
) {
    val container by animateColorAsState(
        targetValue = if (selected) ClaudePrimaryContainer else Color.Transparent,
        animationSpec = ClaudeMotion.effects(),
        label = "tab-container",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) ClaudeDark else ClaudeMuted,
        animationSpec = ClaudeMotion.effects(),
        label = "tab-tint",
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .pointerInput(tab) {
                detectTapGestures(
                    onTap = { onSelect() },
                    onLongPress = { onLongPress() },
                )
            }
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = tab.label
            }
            .padding(horizontal = if (selected) 14.dp else 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(ClaudeMotion.fastEffects()) +
                expandHorizontally(ClaudeMotion.fastSpatial(), expandFrom = Alignment.Start),
            exit = fadeOut(ClaudeMotion.fastEffects()) +
                shrinkHorizontally(ClaudeMotion.fastSpatial(), shrinkTowards = Alignment.Start),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Sheet listing the most recent items for a long-pressed tab. */
@Composable
fun ClaudeRecentSheet(
    tab: Tab,
    rows: List<RecentRow>,
    onDismiss: () -> Unit,
    onOpen: (String) -> Unit,
) {
    ClaudeBottomSheet(onDismiss = onDismiss) {
        RecentSheetContent(tab = tab, rows = rows, onOpen = onOpen)
    }
}

@Composable
fun RecentSheetContent(tab: Tab, rows: List<RecentRow>, onOpen: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Recent ${tab.label.lowercase()}",
            style = MaterialTheme.typography.titleMedium,
            color = ClaudeDark,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
        )
        if (rows.isEmpty()) {
            Text(
                text = "Nothing here yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = ClaudeMuted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        } else {
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp)
                        .pointerInput(row.id) {
                            detectTapGestures { onOpen(row.id) }
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ClaudeSurfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = ClaudeDark,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ClaudeDark,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = row.meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = ClaudeMuted,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

data class RecentRow(val id: String, val title: String, val meta: String = "")
