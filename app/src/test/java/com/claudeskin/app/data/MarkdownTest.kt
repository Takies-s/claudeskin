package com.claudeskin.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTest {

    @Test
    fun `bold and italic nest without losing style`() {
        val spans = Markdown.inline("A **bold *both* end**")
        val both = spans.first { it.text == "both" }
        assertTrue(both.bold)
        assertTrue(both.italic)
        assertEquals("A ", spans.first().text)
    }

    @Test
    fun `inline code keeps literal asterisks`() {
        val spans = Markdown.inline("use `a * b` now")
        val code = spans.first { it.code }
        assertEquals("a * b", code.text)
        assertFalse(code.italic)
    }

    @Test
    fun `link text and url are parsed`() {
        val spans = Markdown.inline("see [docs](https://example.com/x)")
        val link = spans.first { it.link != null }
        assertEquals("docs", link.text)
        assertEquals("https://example.com/x", link.link)
    }

    @Test
    fun `bare url becomes a link without trailing punctuation`() {
        val spans = Markdown.inline("Read https://example.com/a, then go.")
        val link = spans.first { it.link != null }
        assertEquals("https://example.com/a", link.link)
    }

    @Test
    fun `underscores inside identifiers are not emphasis`() {
        val spans = Markdown.inline("snake_case_name stays")
        assertTrue(spans.none { it.italic })
        assertEquals("snake_case_name stays", spans.joinToString("") { it.text })
    }

    @Test
    fun `bullets group into one block with ordered numbering`() {
        val blocks = Markdown.parse("- one\n- two\n\n1. first\n2. second")
        val bullets = blocks.filterIsInstance<MdBlock.Bullet>()
        assertEquals(2, bullets.size)
        assertEquals(2, bullets[0].items.size)
        assertFalse(bullets[0].ordered)
        assertTrue(bullets[1].ordered)
        assertEquals(1, bullets[1].start)
        assertEquals("second", bullets[1].items[1].single().text)
    }

    @Test
    fun `fenced code keeps language and inner blank lines`() {
        val blocks = Markdown.parse("before\n\n```kotlin\nval a = 1\n\nval b = 2\n```\nafter")
        val code = blocks.filterIsInstance<MdBlock.Code>().single()
        assertEquals("kotlin", code.language)
        assertEquals("val a = 1\n\nval b = 2", code.code)
        assertEquals(3, blocks.size)
    }

    @Test
    fun `tilde fence does not close on backticks and vice versa`() {
        val blocks = Markdown.parse("~~~js\nconst a = ```;\n~~~\nafter")
        val code = blocks.filterIsInstance<MdBlock.Code>().single()
        assertEquals("js", code.language)
        assertEquals("const a = ```;", code.code)
        assertTrue(blocks.last() is MdBlock.Paragraph)
    }

    @Test
    fun `longer backtick fence needs an equally long close`() {
        val blocks = Markdown.parse("````text\nstill ``` inside\n````\nafter")
        val code = blocks.filterIsInstance<MdBlock.Code>().single()
        assertEquals("still ``` inside", code.code)
    }

    @Test
    fun `unclosed fence still renders as code`() {
        val blocks = Markdown.parse("```python\nprint(1)")
        val code = blocks.filterIsInstance<MdBlock.Code>().single()
        assertEquals("print(1)", code.code)
    }

    @Test
    fun `quotes collect consecutive lines`() {
        val quote = Markdown.parse("> one\n> two").filterIsInstance<MdBlock.Quote>().single()
        assertEquals(2, quote.lines.size)
        assertEquals("two", quote.lines[1].single().text)
    }

    @Test
    fun `table header and rows parse`() {
        val table = Markdown.parse("| a | b |\n| --- | --- |\n| 1 | 2 |\n")
            .filterIsInstance<MdBlock.Table>()
            .single()
        assertEquals(2, table.header.size)
        assertEquals(1, table.rows.size)
        assertEquals("2", table.rows[0][1].single().text)
    }

    @Test
    fun `single dash table divider still parses`() {
        val table = Markdown.parse("| a | b |\n|-|-|\n| 1 | 2 |\n")
            .filterIsInstance<MdBlock.Table>()
            .single()
        assertEquals(2, table.header.size)
        assertEquals("1", table.rows[0][0].single().text)
    }

    @Test
    fun `headings and rules do not swallow the next paragraph`() {
        val blocks = Markdown.parse("## Title\n\nbody\n\n---\n\nafter")
        assertTrue(blocks[0] is MdBlock.Heading)
        assertEquals(2, blocks[0].let { (it as MdBlock.Heading).level })
        assertTrue(blocks.any { it is MdBlock.Rule })
        assertEquals("after", (blocks.last() as MdBlock.Paragraph).spans.single().text)
    }

    @Test
    fun `paragraph line breaks survive`() {
        val para = Markdown.parse("line one\nline two").filterIsInstance<MdBlock.Paragraph>().single()
        assertEquals("line one\nline two", para.spans.joinToString("") { it.text })
    }

    @Test
    fun `artifacts are extracted per conversation in order`() {
        val convo = Conversation(
            id = "c1",
            title = "Demo",
            updatedAt = 0,
            messages = listOf(
                ChatMessage(id = "m1", role = "user", content = "```js\nnope\n```"),
                ChatMessage(
                    id = "m2",
                    role = "assistant",
                    content = "Here:\n\n```kotlin\nfun a() = 1\n```\n\nand\n\n```sql\nselect 1;\n```",
                ),
            ),
        )
        val artifacts = artifactsOf(listOf(convo))
        assertEquals(2, artifacts.size)
        assertEquals("kotlin", artifacts[0].language)
        assertEquals("sql", artifacts[1].language)
        assertEquals("Demo", artifacts[0].conversationTitle)
    }
}
