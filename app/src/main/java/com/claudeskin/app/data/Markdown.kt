package com.claudeskin.app.data

/**
 * A dependency-free Markdown subset model. Parsing is pure Kotlin so it can be
 * unit-tested on the JVM and reused for artifact extraction.
 */
data class MdSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val strike: Boolean = false,
    val link: String? = null,
)

sealed interface MdBlock {
    data class Paragraph(val spans: List<MdSpan>) : MdBlock
    data class Heading(val level: Int, val spans: List<MdSpan>) : MdBlock
    data class Bullet(
        val items: List<List<MdSpan>>,
        val ordered: Boolean,
        val start: Int = 1,
        val indent: Int = 0,
    ) : MdBlock
    data class Quote(val lines: List<List<MdSpan>>) : MdBlock
    data class Code(val language: String?, val code: String) : MdBlock
    data class Table(
        val header: List<List<MdSpan>>,
        val rows: List<List<List<MdSpan>>>,
    ) : MdBlock
    data object Rule : MdBlock
}

object Markdown {

    private val HeadingRegex = Regex("^ {0,3}(#{1,6})\\s+(.*)$")
    private val RuleRegex = Regex("^ {0,3}([-*_])(?:\\s*\\1){2,}\\s*$")
    private val ListRegex = Regex("^(\\s*)([-*+]|(\\d{1,9})[.)])\\s+(.*)$")
    private val FenceRegex = Regex("^\\s*(`{3,}|~{3,})\\s*([^`]*)$")
    private val TableDividerRegex =
        Regex("^\\s*\\|?\\s*:?-{1,}:?\\s*(\\|\\s*:?-{1,}:?\\s*)+\\|?\\s*$")

    fun parse(markdown: String): List<MdBlock> {
        val blocks = mutableListOf<MdBlock>()
        val lines = markdown.replace("\r\n", "\n").split('\n')
        var i = 0

        fun startsBlock(line: String): Boolean =
            line.isBlank() ||
                FenceRegex.matches(line) ||
                (HeadingRegex.matches(line) && !RuleRegex.matches(line)) ||
                line.trim().startsWith(">") ||
                (ListRegex.matches(line) && !RuleRegex.matches(line)) ||
                RuleRegex.matches(line)

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            val fence = FenceRegex.find(line)
            if (fence != null) {
                val marker = fence.groupValues[1]
                val language = fence.groupValues[2].trim().ifBlank { null }
                val code = StringBuilder()
                i++
                while (i < lines.size) {
                    val candidate = lines[i].trimStart()
                    if (closesFence(candidate, marker)) {
                        i++
                        break
                    }
                    code.appendLine(lines[i])
                    i++
                }
                blocks += MdBlock.Code(language, code.toString().trimEnd())
                continue
            }

            if (RuleRegex.matches(line)) {
                blocks += MdBlock.Rule
                i++
                continue
            }

            val heading = HeadingRegex.find(line)
            if (heading != null) {
                blocks += MdBlock.Heading(
                    level = heading.groupValues[1].length,
                    spans = inline(heading.groupValues[2].trim()),
                )
                i++
                continue
            }

            if (trimmed.startsWith(">")) {
                val quoted = mutableListOf<List<MdSpan>>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    val body = lines[i].trim().removePrefix(">").trim()
                    quoted += inline(body)
                    i++
                }
                blocks += MdBlock.Quote(quoted)
                continue
            }

            if (trimmed.contains('|') && i + 1 < lines.size &&
                TableDividerRegex.matches(lines[i + 1])
            ) {
                val header = splitRow(lines[i]).map { inline(it) }
                i += 2
                val rows = mutableListOf<List<List<MdSpan>>>()
                while (i < lines.size && lines[i].isNotBlank() && lines[i].contains('|')) {
                    rows += splitRow(lines[i]).map { inline(it) }
                    i++
                }
                blocks += MdBlock.Table(header, rows)
                continue
            }

            val list = ListRegex.find(line)
            if (list != null) {
                val indent = list.groupValues[1].replace("\t", "  ").length / 2
                val ordered = list.groupValues[3].isNotEmpty()
                val start = list.groupValues[3].toIntOrNull() ?: 1
                val items = mutableListOf<List<MdSpan>>()
                while (i < lines.size) {
                    val m = ListRegex.find(lines[i]) ?: break
                    if (RuleRegex.matches(lines[i])) break
                    if (m.groupValues[3].isNotEmpty() != ordered) break
                    if (m.groupValues[1].replace("\t", "  ").length / 2 != indent) break
                    items += inline(m.groupValues[4].trim())
                    i++
                }
                blocks += MdBlock.Bullet(items, ordered, start, indent)
                continue
            }

            // paragraph: consecutive plain lines, soft-wrapped with newlines
            val spans = mutableListOf<MdSpan>()
            var first = true
            while (i < lines.size) {
                val l = lines[i]
                if (l.isBlank()) break
                if (!first && startsBlock(l)) break
                if (!first) spans += MdSpan("\n")
                spans += inline(l.trimEnd())
                first = false
                i++
            }
            if (spans.isNotEmpty()) blocks += MdBlock.Paragraph(spans)
        }

        return blocks
    }

    /** A closing fence repeats the opening character at least as many times and adds nothing else. */
    private fun closesFence(candidate: String, marker: String): Boolean {
        if (candidate.isEmpty() || candidate[0] != marker[0]) return false
        val run = candidate.takeWhile { it == marker[0] }
        return run.length >= marker.length && candidate.drop(run.length).isBlank()
    }

    private fun splitRow(line: String): List<String> {
        var body = line.trim()
        if (body.startsWith("|")) body = body.removePrefix("|")
        if (body.endsWith("|")) body = body.removeSuffix("|")
        return body.split('|').map { it.trim() }
    }

    fun inline(text: String): List<MdSpan> =
        parseInline(text, bold = false, italic = false, strike = false, depth = 0)

    private fun parseInline(
        text: String,
        bold: Boolean,
        italic: Boolean,
        strike: Boolean,
        depth: Int,
    ): List<MdSpan> {
        if (depth > 6) return listOf(MdSpan(text, bold, italic, strike = strike))
        val spans = mutableListOf<MdSpan>()
        val buffer = StringBuilder()

        fun flush() {
            if (buffer.isNotEmpty()) {
                spans += MdSpan(buffer.toString(), bold, italic, strike = strike)
                buffer.clear()
            }
        }

        /**
         * Parses `open`...`close` at the current offset. Returns the index just
         * past the closing marker, or -1 when this is not a valid span.
         */
        fun emphasis(
            at: Int,
            open: String,
            close: String,
            nextBold: Boolean,
            nextItalic: Boolean,
            nextStrike: Boolean,
        ): Int {
            if (!text.startsWith(open, at)) return -1
            if (open == "_" || open == "__") {
                val before = text.getOrNull(at - 1)
                if (before != null && (before.isLetterOrDigit())) return -1
            }
            val end = text.indexOf(close, at + open.length)
            if (end <= at + open.length) return -1
            val inner = text.substring(at + open.length, end)
            if (inner.isBlank() || inner.first().isWhitespace() || inner.last().isWhitespace()) return -1
            if ((close == "_" || close == "__") && text.getOrNull(end + close.length)?.isLetterOrDigit() == true) return -1
            flush()
            spans += parseInline(inner, nextBold, nextItalic, nextStrike, depth + 1)
            return end + close.length
        }

        var i = 0
        while (i < text.length) {
            val rest = text.substring(i)
            when {
                rest.startsWith("```") -> {
                    val end = text.indexOf("```", i + 3)
                    if (end > i + 3) {
                        flush()
                        spans += MdSpan(text.substring(i + 3, end).trim(), code = true)
                        i = end + 3
                    } else {
                        buffer.append("```")
                        i += 3
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) {
                        flush()
                        spans += MdSpan(text.substring(i + 1, end), code = true)
                        i = end + 1
                    } else {
                        buffer.append('`')
                        i++
                    }
                }
                rest.startsWith("**") -> {
                    val next = emphasis(i, "**", "**", true, italic, strike)
                    if (next < 0) { buffer.append("**"); i += 2 } else i = next
                }
                rest.startsWith("__") -> {
                    val next = emphasis(i, "__", "__", true, italic, strike)
                    if (next < 0) { buffer.append("__"); i += 2 } else i = next
                }
                rest.startsWith("~~") -> {
                    val next = emphasis(i, "~~", "~~", bold, italic, true)
                    if (next < 0) { buffer.append("~~"); i += 2 } else i = next
                }
                text[i] == '*' || text[i] == '_' -> {
                    val mark = text[i].toString()
                    val next = emphasis(i, mark, mark, bold, true, strike)
                    if (next < 0) { buffer.append(text[i]); i++ } else i = next
                }
                text[i] == '[' -> {
                    val close = text.indexOf(']', i + 1)
                    val openUrl = if (close > 0) text.indexOf('(', close + 1) else -1
                    val closeUrl = if (openUrl > 0) text.indexOf(')', openUrl + 1) else -1
                    if (close > i + 1 && openUrl == close + 1 && closeUrl > openUrl + 1) {
                        flush()
                        val url = text.substring(openUrl + 1, closeUrl).trim()
                        val label = parseInline(text.substring(i + 1, close), bold, italic, strike, depth + 1)
                        spans += label.map { it.copy(link = url) }
                        i = closeUrl + 1
                    } else {
                        buffer.append('[')
                        i++
                    }
                }
                rest.startsWith("http://") || rest.startsWith("https://") -> {
                    var end = i
                    while (end < text.length && !text[end].isWhitespace()) end++
                    var url = text.substring(i, end)
                    url = url.trimEnd('.', ',', ';', ':', '!', '?', ')')
                    if (url.length > 8) {
                        flush()
                        spans += MdSpan(url, bold, italic, link = url, strike = strike)
                        i += url.length
                    } else {
                        buffer.append(text[i])
                        i++
                    }
                }
                text[i] == '\n' -> {
                    flush()
                    spans += MdSpan("\n")
                    i++
                }
                else -> {
                    buffer.append(text[i])
                    i++
                }
            }
        }
        flush()
        return spans
    }
}

/** Fenced code blocks pulled out of a reply, in document order. */
data class Artifact(
    val conversationId: String,
    val conversationTitle: String,
    val messageId: String,
    val language: String?,
    val code: String,
    val index: Int,
    val conversationUpdatedAt: Long = 0L,
)

fun artifactsOf(conversations: List<Conversation>): List<Artifact> = buildList {
    conversations.forEach { convo ->
        convo.messages.filter { it.role == "assistant" && !it.isError }.forEach { message ->
            Markdown.parse(message.content)
                .filterIsInstance<MdBlock.Code>()
                .forEachIndexed { index, block ->
                    if (block.code.isNotBlank()) {
                        add(
                            Artifact(
                                conversationId = convo.id,
                                conversationTitle = convo.title.ifBlank { "New chat" },
                                messageId = message.id,
                                language = block.language,
                                code = block.code,
                                index = index,
                                conversationUpdatedAt = convo.updatedAt,
                            ),
                        )
                    }
                }
        }
    }
}.sortedByDescending { it.conversationUpdatedAt }
