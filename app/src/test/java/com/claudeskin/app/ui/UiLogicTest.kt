package com.claudeskin.app.ui

import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.OpenRouterModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiLogicTest {

    private val now = 1_800_000_000_000L

    @Test
    fun `relative time buckets`() {
        assertEquals("Now", relativeTime(now - 20_000, now))
        assertEquals("5m", relativeTime(now - 5 * 60_000, now))
        assertEquals("3h", relativeTime(now - 3 * 3_600_000, now))
        assertEquals("2d", relativeTime(now - 2 * 86_400_000L, now))
        assertTrue(relativeTime(now - 30L * 86_400_000L, now).isNotEmpty())
    }

    @Test
    fun `future timestamps do not produce negative ages`() {
        assertEquals("Now", relativeTime(now + 10_000, now))
    }

    @Test
    fun `drawer groups by recency`() {
        val today = Conversation("a", "today", emptyList(), now - 3_600_000)
        val yesterday = Conversation("b", "yesterday", emptyList(), now - 26 * 3_600_000L)
        val lastWeek = Conversation("c", "week", emptyList(), now - 3 * 86_400_000L)
        val old = Conversation("d", "old", emptyList(), now - 40 * 86_400_000L)

        val groups = groupByDay(listOf(old, today, lastWeek, yesterday), now)
        assertEquals(listOf("Today", "Yesterday", "Previous 7 days", "Older"), groups.map { it.first })
        assertEquals("a", groups[0].second.single().id)
    }

    @Test
    fun `model pill drops provider and Claude prefix`() {
        val model = OpenRouterModel(
            id = "anthropic/claude-sonnet-5.5",
            name = "Anthropic: Claude Sonnet 5.5",
            provider = "Anthropic",
        )
        assertEquals("Sonnet 5.5", shortModelName(model))
    }

    @Test
    fun `model pill falls back when name is empty`() {
        val model = OpenRouterModel(id = "x/y", name = "", provider = "X")
        assertEquals("y", shortModelName(model))
        assertEquals("Claude", shortModelName(null))
    }
}
