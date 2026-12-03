package com.claudeskin.app.data

/**
 * A local coding session. Claude Code sessions live on Anthropic's servers; this
 * is the honest offline equivalent: a named workspace with a repo and branch that
 * keeps the chats you had while working on it.
 */
data class CodeSession(
    val id: String,
    val title: String,
    val repo: String = "",
    val branch: String = "main",
    val conversationId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val subtitle: String
        get() = listOf(repo.ifBlank { "No repo" }, branch.ifBlank { "main" })
            .filter { it.isNotBlank() }
            .joinToString(" · ")
}

/** Prompt preamble that gives the model the session's context on the first turn. */
fun sessionPreamble(session: CodeSession): String = buildString {
    append("I'm working in a coding session")
    if (session.title.isNotBlank()) append(" called \"${session.title}\"")
    append(".")
    if (session.repo.isNotBlank()) append(" Repo: ${session.repo}.")
    if (session.branch.isNotBlank()) append(" Branch: ${session.branch}.")
    append("\n\n")
}
