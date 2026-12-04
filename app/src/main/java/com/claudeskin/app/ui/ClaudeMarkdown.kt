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
val highlighted = remember(language, code) { highlightCode(language, code) }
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
                    text = highlighted,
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

// ---------- code highlighting ----------
// The real app ships per-language grammars (assets/peghl/*.peg); this compact
// tokenizer covers the common families (C-like, JS/TS, Python, shell, SQL).

private enum class LangFamily { CLike, JavaScript, Python, Shell, SQL, Other }

private val CodeCommentStyle = SpanStyle(color = Color(0xFF8A857B), fontStyle = FontStyle.Italic)
private val CodeStringStyle = SpanStyle(color = Color(0xFF4C7A5B))
private val CodeNumberStyle = SpanStyle(color = Color(0xFF7A5CB4))
private val CodeKeywordStyle = SpanStyle(color = Color(0xFFB4563F))
private val CodeFunctionStyle = SpanStyle(color = Color(0xFF2F6FA8))

private val CLikeKeywords = setOf(
    "abstract", "as", "assert", "async", "await", "bool", "boolean", "break", "case", "catch",
    "char", "class", "const", "constexpr", "continue", "default", "defer", "do", "double", "else",
    "enum", "export", "extends", "extern", "false", "final", "finally", "float", "fn", "for",
    "fun", "func", "if", "impl", "implements", "import", "in", "inline", "instanceof", "int",
    "interface", "internal", "is", "let", "long", "match", "mod", "mut", "namespace", "new",
    "nil", "none", "null", "object", "open", "operator", "override", "package", "private",
    "protected", "public", "pub", "readonly", "ref", "return", "sealed", "self", "short",
    "sizeof", "static", "struct", "super", "switch", "this", "throw", "throws", "trait",
    "true", "try", "type", "typedef", "union", "use", "val", "var", "virtual", "void",
    "volatile", "when", "where", "while", "with", "yield",
)

private val JsKeywords = setOf(
    "as", "async", "await", "break", "case", "catch", "class", "const", "continue", "debugger",
    "default", "delete", "do", "else", "enum", "export", "extends", "false", "finally", "for",
    "from", "function", "get", "if", "implements", "import", "in", "instanceof", "interface",
    "let", "new", "null", "of", "private", "protected", "public", "readonly", "return", "set",
    "static", "super", "switch", "this", "throw", "true", "try", "type", "typeof", "undefined",
    "var", "void", "while", "yield",
)

private val PythonKeywords = setOf(
    "and", "as", "assert", "async", "await", "break", "class", "continue", "def", "del", "elif",
    "else", "except", "False", "finally", "for", "from", "global", "if", "import", "in", "is",
    "lambda", "None", "nonlocal", "not", "or", "pass", "raise", "return", "True", "try",
    "while", "with", "yield", "self",
)

private val ShellKeywords = setOf(
    "awk", "break", "case", "cd", "continue", "do", "done", "echo", "elif", "else", "esac",
    "eval", "exec", "exit", "export", "fi", "for", "function", "getopts", "if", "in", "local",
    "printf", "read", "readonly", "return", "select", "set", "shift", "source", "then", "trap",
    "unset", "until", "while",
)

private val SqlKeywords = setOf(
    "add", "all", "alter", "and", "as", "asc", "begin", "between", "by", "case", "check",
    "column", "commit", "constraint", "create", "cross", "default", "delete", "desc",
    "distinct", "drop", "else", "end", "exists", "foreign", "from", "full", "group", "having",
    "in", "index", "inner", "insert", "intersect", "into", "is", "join", "key", "left", "like",
    "limit", "natural", "not", "null", "on", "or", "order", "outer", "primary", "references",
    "right", "rollback", "select", "set", "table", "then", "union", "unique", "update",
    "values", "view", "when", "where", "with",
)

private fun familyOf(language: String?): LangFamily {
    val lang = (language ?: "").lowercase().trim()
    return when (lang.substringBefore('-').substringBefore(' ')) {
        "kotlin", "kt", "java", "swift", "c", "cpp", "c++", "cc", "h", "hpp", "csharp", "cs",
        "go", "golang", "rust", "rs", "php", "ruby", "rb", "dart", "scala", "groovy",
        "objectivec", "objc", "css" -> LangFamily.CLike
        "javascript", "js", "typescript", "ts", "jsx", "tsx" -> LangFamily.JavaScript
        "python", "py", "r", "julia" -> LangFamily.Python
        "shell", "sh", "bash", "zsh", "console" -> LangFamily.Shell
        "sql", "postgresql", "postgres", "pgsql", "sqlite", "mysql" -> LangFamily.SQL
        else -> LangFamily.Other
    }
}

private fun keywordsFor(language: String?): Set<String> = when (familyOf(language)) {
    LangFamily.CLike -> CLikeKeywords
    LangFamily.JavaScript -> JsKeywords
    LangFamily.Python -> PythonKeywords
    LangFamily.Shell -> ShellKeywords
    LangFamily.SQL -> SqlKeywords
    LangFamily.Other -> emptySet()
}

/** Compact syntax colorizer for code cards (mirrors the reference grammars' families). */
private fun highlightCode(language: String?, code: String): AnnotatedString =
    buildAnnotatedString {
        val family = familyOf(language)
        val keywords = keywordsFor(language)
        val lineComment = when (family) {
            LangFamily.Python, LangFamily.Shell -> "#"
            LangFamily.SQL -> "--"
            else -> "//"
        }
        val blockComments = family != LangFamily.Shell && family != LangFamily.SQL
        val n = code.length
        var i = 0
        while (i < n) {
            val c = code[i]
            val next = if (i + 1 < n) code[i + 1] else ' '
            if (family == LangFamily.Python && c == '"' && next == '"' && i + 2 < n && code[i + 2] == '"') {
                val end = (code.indexOf("\"\"\"", i + 3).takeIf { it >= 0 }?.plus(3)) ?: n
                pushStyle(CodeCommentStyle)
                append(code.substring(i, end))
                pop()
                i = end
                continue
            }
            if (blockComments && c == '/' && next == '*') {
                val close = code.indexOf("*/", i + 2)
                val end = if (close >= 0) close + 2 else n
                pushStyle(CodeCommentStyle)
                append(code.substring(i, end))
                pop()
                i = end
                continue
            }
            if (c == '#' && lineComment == "#" || c == '/' && lineComment == "//" && next == '/') {
                val newline = code.indexOf('\n', i)
                val end = if (newline >= 0) newline + 1 else n
                pushStyle(CodeCommentStyle)
                append(code.substring(i, end))
                pop()
                i = end
                continue
            }
            if (c == '"' || c == '\'' || c == '`') {
                var j = i + 1
                while (j < n) {
                    val sj = code[j]
                    if (sj == '\\') {
                        j += 2
                        continue
                    }
                    if (sj == c || sj == '\n') break
                    j++
                }
                val end = (j + 1).coerceAtMost(n)
                pushStyle(CodeStringStyle)
                append(code.substring(i, end))
                pop()
                i = end
                continue
            }
            if (c.isDigit()) {
                var j = i
                while (j < n && (code[j].isLetterOrDigit() || code[j] in "._")) j++
                pushStyle(CodeNumberStyle)
                append(code.substring(i, j))
                pop()
                i = j
                continue
            }
            if (c.isLetter() || c == '_') {
                var j = i
                while (j < n && (code[j].isLetterOrDigit() || code[j] == '_')) j++
                val word = code.substring(i, j)
                var k = j
                while (k < n && code[k] == ' ') k++
                val isCall = k < n && code[k] == '('
                if (word in keywords || isCall) pushStyle(
                    if (word in keywords) CodeKeywordStyle else CodeFunctionStyle,
                )
                append(word)
                if (word in keywords || isCall) pop()
                i = j
                continue
            }
            append(c)
            i++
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
