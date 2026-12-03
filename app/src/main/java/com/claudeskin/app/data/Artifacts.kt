package com.claudeskin.app.data

/** What a fenced block most usefully is, for filtering and previewing. */
enum class ArtifactKind(val label: String) {
    Web("Web"),
    Code("Code"),
    Data("Data"),
    Text("Text"),
}

/** A fenced block detached from its chat, ready to render or hand to a WebView. */
data class ArtifactContent(
    val title: String,
    val language: String?,
    val code: String,
) {
    val kind: ArtifactKind = kindOf(language, code)
    val isPreviewable: Boolean = kind == ArtifactKind.Web
}

fun Artifact.content(): ArtifactContent =
    ArtifactContent(
        title = titleFor(language, code, conversationTitle),
        language = language,
        code = code,
    )

fun kindOf(language: String?, code: String): ArtifactKind {
    val lang = language?.trim()?.lowercase().orEmpty()
    val head = code.trimStart().take(64).lowercase()
    return when {
        lang in setOf("html", "htm") || head.startsWith("<!doctype html") -> ArtifactKind.Web
        lang == "svg" || head.startsWith("<svg") -> ArtifactKind.Web
        lang in setOf("jsx", "tsx", "vue", "svelte") -> ArtifactKind.Web
        lang in setOf("json", "yaml", "yml", "toml", "xml", "csv", "sql") -> ArtifactKind.Data
        lang.isBlank() && code.isBlank() -> ArtifactKind.Text
        else -> ArtifactKind.Code
    }
}

/** Titles read like Claude's: an HTML comment, a markdown heading, or the chat name. */
fun titleFor(language: String?, code: String, fallback: String): String {
    val firstLines = code.lineSequence().take(6).map { it.trim() }.filter { it.isNotEmpty() }
    val comment = firstLines.firstOrNull {
        it.startsWith("<!--") || it.startsWith("//") || it.startsWith("#") || it.startsWith("--")
    }?.trimStart('<', '!', '-', '/', '#', ' ')?.trimEnd('-', '>')?.trim()
    if (!comment.isNullOrBlank() && comment.length <= 60) return comment

    val heading = firstLines.firstOrNull { it.startsWith("# ") }
    if (heading != null && heading.length <= 60) return heading.removePrefix("# ").trim()

    val suffix = language?.lowercase()?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
    return fallback.ifBlank { "Artifact" } + suffix
}

/** HTML/SVG wrapped so a plain WebView can preview it without a server. */
fun ArtifactContent.previewHtml(): String? {
    if (!isPreviewable) return null
    val lang = language?.trim()?.lowercase()
    val body = code.trim()
    val isDocument = body.startsWith("<!doctype", ignoreCase = true) ||
        body.startsWith("<html", ignoreCase = true)
    if (isDocument) return body

    val isSvg = lang == "svg" || body.startsWith("<svg")
    val style = if (isSvg) {
        "html,body{margin:0;height:100%;display:flex;align-items:center;justify-content:center;background:#FAF9F5}"
    } else {
        "body{font-family:system-ui,sans-serif;padding:16px;background:#FAF9F5;color:#262624}"
    }
    return """
        <!doctype html>
        <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
        <style>$style</style>
        </head><body>$body</body></html>
    """.trimIndent()
}

/**
 * Artifacts worth surfacing inline in a chat: pages always, code once it's long
 * enough that opening it beats reading it in the bubble.
 */
fun snippetsOf(content: String, fallbackTitle: String = "Artifact"): List<ArtifactContent> =
    Markdown.parse(content)
        .filterIsInstance<MdBlock.Code>()
        .filter { it.code.isNotBlank() }
        .map { block ->
            ArtifactContent(
                title = titleFor(block.language, block.code, fallbackTitle),
                language = block.language,
                code = block.code,
            )
        }
        .filter { it.isPreviewable || it.code.lineSequence().count() >= 6 }

/** Three-line teaser used on artifact cards. */
fun teaser(code: String, lines: Int = 3): String =
    code.lineSequence()
        .filter { it.isNotBlank() }
        .take(lines)
        .joinToString("\n")
        .take(220)

fun artifactsMatching(
    conversations: List<Conversation>,
    kind: ArtifactKind?,
    query: String,
): List<Artifact> {
    val all = artifactsOf(conversations)
    val needle = query.trim()
    return all.filter { artifact ->
        val content = artifact.content()
        val kindOk = kind == null || content.kind == kind
        val queryOk = needle.isBlank() ||
            content.title.contains(needle, ignoreCase = true) ||
            artifact.conversationTitle.contains(needle, ignoreCase = true) ||
            content.code.contains(needle, ignoreCase = true) ||
            (artifact.language?.contains(needle, ignoreCase = true) == true)
        kindOk && queryOk
    }
}
