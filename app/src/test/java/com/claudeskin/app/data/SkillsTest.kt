package com.claudeskin.app.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillsTest {

    @Test
    fun `promptFor returns null when nothing is enabled`() {
        assertNull(SkillStore.promptFor(emptyList()))
        assertNull(
            SkillStore.promptFor(
                listOf(
                    Skill(id = "1", name = "Off", instructions = "x", enabled = false),
                    Skill(id = "2", name = "Blank", instructions = "  ", enabled = true),
                ),
            ),
        )
    }

    @Test
    fun `promptFor folds enabled skills into one system block`() {
        val prompt = SkillStore.promptFor(
            listOf(
                Skill(id = "1", name = "Concise", instructions = "Be brief."),
                Skill(id = "2", name = "Tests", instructions = "Always add tests.", enabled = false),
            ),
        )

        assertTrue(prompt!!.startsWith("Skills the user has enabled"))
        assertTrue(prompt.contains("## Concise"))
        assertTrue(prompt.contains("Be brief."))
        assertTrue(!prompt.contains("Tests"))
    }

    @Test
    fun `skills round-trip through a file`() {
        val file = File.createTempFile("skills", ".json")
        val skills = listOf(Skill(id = "a", name = "Skim", instructions = "Answer with a summary."))

        SkillStore.save(file, skills)
        val loaded = SkillStore.load(file)

        assertEquals(1, loaded.size)
        assertEquals("Skim", loaded[0].name)
        assertEquals("Answer with a summary.", loaded[0].instructions)
        file.delete()
    }

    @Test
    fun `loading a corrupt file starts fresh`() {
        val file = File.createTempFile("skills-bad", ".json")
        file.writeText("{ not valid json")
        assertEquals(0, SkillStore.load(file).size)
        assertEquals(0, SkillStore.load(File("/definitely/missing/skills.json")).size)
        file.delete()
    }
}
