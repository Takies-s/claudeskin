package com.claudeskin.app.data

/**
 * A local coding session. Claude Code sessions live on Anthropic's servers; this
 * is the honest offline equivalent: a named workspace with a repo, a branch and
 * optional standing instructions that ride along as a system prompt on every
 * message sent from the session's chat.
 */
data class CodeSession(
    val id: String,
    val title: String,
    val repo: String = "",
    val branch: String = "main",
    /** Standing instructions, sent with every turn. Null for sessions saved before 2.0. */
    val instructions: String? = null,
    val conversationId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val subtitle: String
        get() = listOf(repo.ifBlank { "No repo" }, branch.ifBlank { "main" })
            .filter { it.isNotBlank() }
            .joinToString(" · ")
}

/** The system turn sent with every generation in a session's chat. */
fun sessionSystemPrompt(session: CodeSession): String = buildString {
    append("You are Claude Code, a focused coding partner.")
    if (session.title.isNotBlank()) append(" The user is working in a coding session called \"${session.title}\".")
    if (session.repo.isNotBlank()) append(" Repository: ${session.repo}.")
    if (session.branch.isNotBlank()) append(" Branch: ${session.branch}.")
    append("\n\n")
    append(
        "Work like a code reviewer sitting next to the user: prefer complete, runnable " +
            "code in fenced blocks with a language tag; keep edits minimal and say what " +
            "changed; flag risks, edge cases and anything you can't see from here.",
    )
    append("\n\n")
    append("You can't run commands or touch a filesystem — the user pastes output and code.")
    session.instructions?.trim()?.takeIf { it.isNotBlank() }?.let {
        append("\n\nStanding instructions from the user:\n")
        append(it.trim())
    }
}
