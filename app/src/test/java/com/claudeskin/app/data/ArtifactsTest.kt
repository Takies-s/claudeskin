package com.claudeskin.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtifactsTest {

    @Test
    fun kindsFollowTheLanguage() {
        assertEquals(ArtifactKind.Web, kindOf("html", "<div/>"))
        assertEquals(ArtifactKind.Web, kindOf("svg", "<svg></svg>"))
        assertEquals(ArtifactKind.Web, kindOf("tsx", "export default () => null"))
        assertEquals(ArtifactKind.Web, kindOf(null, "<!doctype html><html></html>"))
        assertEquals(ArtifactKind.Data, kindOf("sql", "select 1"))
        assertEquals(ArtifactKind.Data, kindOf("json", "{}"))
        assertEquals(ArtifactKind.Code, kindOf("kotlin", "fun main() {}"))
        assertEquals(ArtifactKind.Text, kindOf(null, ""))
    }

    @Test
    fun titlesPreferLeadingCommentsThenChatName() {
        assertEquals(
            "Pricing page",
            titleFor("html", "<!-- Pricing page -->\n<h1>x</h1>", "Chat"),
        )
        assertEquals("Notes", titleFor("markdown", "# Notes\nbody", "Chat"))
        assertEquals("Chat (kotlin)", titleFor("kotlin", "fun main() {}", "Chat"))
        assertEquals("Artifact", titleFor(null, "", ""))
    }

    @Test
    fun previewWrapsSvgAndRejectsPlainCode() {
        val svg = ArtifactContent("logo", "svg", "<svg width=\"10\"></svg>")
        val html = svg.previewHtml()
        assertNotNull(html)
        assertTrue(html!!.startsWith("<!doctype html>"))
        assertTrue(html.contains("<svg width=\"10\"></svg>"))

        val kotlin = ArtifactContent("f", "kotlin", "fun main() {}")
        assertNull(kotlin.previewHtml())
        assertFalse(kotlin.isPreviewable)
    }

    @Test
    fun fullDocumentsPassThroughUntouched() {
        val doc = ArtifactContent("p", "html", "<!DOCTYPE html>\n<html><body>hi</body></html>")
        assertEquals(doc.code, doc.previewHtml())
    }

    @Test
    fun matchingFiltersByKindAndQuery() {
        val conversations = listOf(
            Conversation(
                id = "c1",
                title = "Site work",
                updatedAt = 10L,
                messages = listOf(
                    ChatMessage(
                        id = "m1",
                        role = "assistant",
                        content = """
                            ```html
                            <!-- Pricing page -->
                            <html><body>plans</body></html>
                            ```

                            ```sql
                            select plan from subscriptions;
                            ```
                        """.trimIndent(),
                    ),
                ),
            ),
        )

        assertEquals(2, artifactsMatching(conversations, null, "").size)
        assertEquals(1, artifactsMatching(conversations, ArtifactKind.Web, "").size)
        assertEquals(1, artifactsMatching(conversations, ArtifactKind.Data, "").size)
        assertEquals(1, artifactsMatching(conversations, null, "pricing").size)
        assertEquals(0, artifactsMatching(conversations, null, "nonsense").size)
    }

    @Test
    fun inlineSnippetsSkipTrivialBlocksButKeepPages() {
        val short = "```kotlin\nval x = 1\n```"
        assertTrue(snippetsOf(short).isEmpty())

        val page = "```html\n<!doctype html><html><body>x</body></html>\n```"
        assertEquals(1, snippetsOf(page).size)

        val longCode = "```kotlin\n" + (1..8).joinToString("\n") { "val v$it = $it" } + "\n```"
        assertEquals(1, snippetsOf(longCode).size)
    }

    @Test
    fun sessionsCarryRepoAndBranchIntoThePrompt() {
        val session = CodeSession(
            id = "s",
            title = "Fix crash",
            repo = "takies/claudeskin",
            branch = "fix/onboarding",
        )
        assertEquals("takies/claudeskin · fix/onboarding", session.subtitle)
        val prompt = sessionSystemPrompt(session)
        assertTrue(prompt.contains("Fix crash"))
        assertTrue(prompt.contains("takies/claudeskin"))
        assertTrue(prompt.contains("fix/onboarding"))
        assertFalse(prompt.contains("Standing instructions"))
    }

    @Test
    fun sessionInstructionsRideInTheSystemPrompt() {
        val session = CodeSession(
            id = "s",
            title = "Fix crash",
            instructions = "  Kotlin only. Keep diffs small.  ",
        )
        val prompt = sessionSystemPrompt(session)
        assertTrue(prompt.contains("Standing instructions"))
        assertTrue(prompt.contains("Kotlin only. Keep diffs small."))
        assertFalse(prompt.contains("Repository:"))
    }
}
