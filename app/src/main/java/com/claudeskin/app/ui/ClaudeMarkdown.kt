package com.claudeskin.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant
import com.claudeskin.app.theme.assistantTextStyle

private sealed interface MarkdownBlock {
    data class Prose(val text: String) : MarkdownBlock
    data class Code(val language: String?, val code: String) : MarkdownBlock
}

private fun parseBlocks(markdown: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val prose = StringBuilder()
    val code = StringBuilder()
    var inCode = false
    var language: String? = null

    markdown.lines().forEach { line ->
        val trimmed = line.trimStart()
        if (!inCode && trimmed.startsWith("```")) {
            if (prose.isNotBlank()) {
                blocks.add(MarkdownBlock.Prose(prose.toString().trim()))
            }
            prose.clear()
            inCode = true
            language = trimmed.removePrefix("```").trim().ifBlank { null }
        } else if (inCode && trimmed.startsWith("```")) {
            blocks.add(MarkdownBlock.Code(language, code.toString().trimEnd()))
            code.clear()
            inCode = false
            language = null
        } else if (inCode) {
            code.appendLine(line)
        } else {
            prose.appendLine(line)
        }
    }

    if (inCode) {
        blocks.add(MarkdownBlock.Code(language, code.toString().trimEnd()))
    } else if (prose.isNotBlank()) {
        blocks.add(MarkdownBlock.Prose(prose.toString().trim()))
    }
    return blocks
}

/**
 * Small subset of Markdown: bold, italics, inline code and links, plus fenced
 * code blocks rendered as Claude-style code cards.
 */
@Composable
fun MarkdownMessage(content: String, modifier: Modifier = Modifier) {
    val blocks = remember(content) { parseBlocks(content) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Prose -> {
                    Text(
                        text = markdownAnnotated(block.text),
                        style = assistantTextStyle(),
                        color = ClaudeDark,
                    )
                }
                is MarkdownBlock.Code -> CodeCard(block.language, block.code)
            }
        }
    }
}

@Composable
private fun CodeCard(language: String?, code: String) {
    val clipboard = LocalClipboardManager.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ClaudeSurfaceVariant,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = language?.uppercase()?.ifBlank { "CODE" } ?: "CODE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeMuted,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Copy",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(code))
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                Text(
                    text = code,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = ClaudeDark,
                    ),
                    softWrap = false,
                )
            }
        }
    }
}

private val HeadingRegex = Regex("^(#{1,6})\\s+(.*)$")
private val RuleRegex = Regex("^[-*_]{3,}$")

private fun markdownAnnotated(text: String): AnnotatedString = buildAnnotatedString {
    val lines = text.split('\n')
    lines.forEachIndexed { index, rawLine ->
        val isQuote = rawLine.trimStart().startsWith(">")
        val line = if (isQuote) {
            rawLine.trimStart().substringAfter(">").trim()
        } else {
            rawLine.trimEnd()
        }
        val heading = HeadingRegex.find(line)
        val ordered = Regex("^(\\d{1,9})[.)]\\s+(.*)$").find(line.trim())
        val orderedNum = ordered?.groupValues?.get(1).orEmpty()
        val orderedText = ordered?.groupValues?.get(2).orEmpty()
        when {
            isQuote -> {
                pushStyle(
                    SpanStyle(
                        fontStyle = FontStyle.Italic,
                        color = ClaudeMuted,
                    ),
                )
                appendInline(line)
                pop()
            }
            RuleRegex.matches(line.trim()) -> Unit
            heading != null -> {
                val level = heading.groupValues[1].length
                val size = when (level) {
                    1 -> 22.sp
                    2 -> 20.sp
                    else -> 18.sp
                }
                pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = size))
                append(heading.groupValues[2])
                pop()
            }
            ordered != null -> {
                append(orderedNum)
                append(".  ")
                appendInline(orderedText)
            }
            line.startsWith("- ") -> {
                append("•  ")
                appendInline(line.removePrefix("- "))
            }
            line.startsWith("* ") -> {
                append("•  ")
                appendInline(line.removePrefix("* "))
            }
            else -> appendInline(line)
        }
        if (index != lines.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.appendInline(text: String) {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append("**")
                    i += 2
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = Color(0xFFEDEBE4),
                        ),
                    )
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('`')
                    i++
                }
            }
            text.startsWith("*", i) -> {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }
            text.startsWith("[", i) -> {
                val close = text.indexOf(']', i + 1)
                val openUrl = if (close > 0) text.indexOf('(', close + 1) else -1
                val closeUrl = if (openUrl > 0) text.indexOf(')', openUrl + 1) else -1
                if (close > i + 1 && openUrl == close + 1 && closeUrl > openUrl + 1) {
                    pushStyle(
                        SpanStyle(
                            color = ClaudeOrange,
                            textDecoration = TextDecoration.Underline,
                        ),
                    )
                    append(text.substring(i + 1, close))
                    pop()
                    i = closeUrl + 1
                } else {
                    append('[')
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}
