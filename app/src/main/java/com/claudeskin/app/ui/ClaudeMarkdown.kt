package com.claudeskin.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claudeskin.app.data.Markdown
import com.claudeskin.app.data.MdBlock
import com.claudeskin.app.data.MdSpan
import com.claudeskin.app.theme.ClaudeDark
import com.claudeskin.app.theme.ClaudeMono
import com.claudeskin.app.theme.ClaudeMuted
import com.claudeskin.app.theme.ClaudeOrange
import com.claudeskin.app.theme.ClaudeOutline
import com.claudeskin.app.theme.ClaudeSurfaceVariant
import com.claudeskin.app.theme.assistantTextStyle

@Composable
fun MarkdownMessage(content: String, modifier: Modifier = Modifier) {
    val blocks = remember(content) { Markdown.parse(content) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Paragraph -> Text(
                    text = annotated(block.spans),
                    style = assistantTextStyle(),
                    color = ClaudeDark,
                )

                is MdBlock.Heading -> Text(
                    text = annotated(block.spans),
                    style = assistantTextStyle().copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = when (block.level) {
                            1 -> 23.sp
                            2 -> 21.sp
                            else -> 18.5.sp
                        },
                        lineHeight = when (block.level) {
                            1 -> 31.sp
                            2 -> 29.sp
                            else -> 27.sp
                        },
                    ),
                    color = ClaudeDark,
                )

                is MdBlock.Bullet -> BulletBlock(block)

                is MdBlock.Quote -> QuoteBlock(block)

                is MdBlock.Code -> CodeCard(block.language, block.code)

                is MdBlock.Table -> TableBlock(block)

                MdBlock.Rule -> HorizontalDivider(
                    color = ClaudeOutline,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun BulletBlock(block: MdBlock.Bullet) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (block.indent * 14).dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        block.items.forEachIndexed { index, item ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(
                    text = if (block.ordered) "${block.start + index}." else "•",
                    style = assistantTextStyle(),
                    color = if (block.ordered) ClaudeMuted else ClaudeDark,
                    modifier = Modifier
                        .width(if (block.ordered) 26.dp else 18.dp)
                        .padding(top = if (block.ordered) 0.dp else 0.dp),
                )
                Text(
                    text = annotated(item),
                    style = assistantTextStyle(),
                    color = ClaudeDark,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun QuoteBlock(block: MdBlock.Quote) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(ClaudeOutline),
        )
        Spacer(modifier = Modifier.size(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            block.lines.forEach { line ->
                Text(
                    text = annotated(line),
                    style = assistantTextStyle().copy(
                        fontStyle = FontStyle.Italic,
                        color = ClaudeMuted,
                    ),
                )
            }
        }
    }
}

@Composable
private fun TableBlock(block: MdBlock.Table) {
    val columns = maxOf(block.header.size, block.rows.maxOfOrNull { it.size } ?: 0)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ClaudeOutline),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            TableRow(cells = block.header, columns = columns, header = true)
            HorizontalDivider(color = ClaudeOutline)
            block.rows.forEachIndexed { index, row ->
                TableRow(cells = row, columns = columns, header = false)
                if (index != block.rows.lastIndex) {
                    HorizontalDivider(color = ClaudeOutline.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun TableRow(cells: List<List<MdSpan>>, columns: Int, header: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        repeat(columns) { index ->
            Text(
                text = annotated(cells.getOrNull(index).orEmpty()),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = ClaudeDark,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            )
        }
    }
}

@Composable
private fun CodeCard(language: String?, code: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            kotlinx.coroutines.delay(2000)
            copied = false
        }
    }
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
                    text = if (copied) "Copied" else "Copy",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClaudeOrange,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(code))
                            copied = true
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
                        fontFamily = ClaudeMono,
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

fun annotated(spans: List<MdSpan>): AnnotatedString = buildAnnotatedString {
    spans.forEach { span ->
        val start = length
        pushStyle(
            SpanStyle(
                fontWeight = if (span.bold) FontWeight.SemiBold else null,
                fontStyle = if (span.italic) FontStyle.Italic else null,
                fontFamily = if (span.code) ClaudeMono else null,
                fontSize = if (span.code) 15.5.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                background = if (span.code) Color(0xFFEDEBE4) else Color.Unspecified,
                textDecoration = when {
                    span.strike && span.link != null -> TextDecoration.combine(
                        listOf(TextDecoration.LineThrough, TextDecoration.Underline),
                    )
                    span.strike -> TextDecoration.LineThrough
                    span.link != null -> TextDecoration.Underline
                    else -> null
                },
                color = if (span.link != null) ClaudeOrange else Color.Unspecified,
            ),
        )
        append(span.text)
        pop()
        if (span.link != null) {
            addLink(LinkAnnotation.Url(span.link), start, length)
        }
    }
}
