package com.claudeskin.app.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

/**
 * A reusable instruction pack — the honest local equivalent of Claude's Skills.
 * Enabled skills are appended to the system prompt on every generation.
 */
data class Skill(
    val id: String,
    val name: String,
    val instructions: String,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

object SkillStore {
    private val gson = Gson()

    fun load(file: File): List<Skill> = try {
        if (file.exists()) {
            val type = object : TypeToken<List<Skill>>() {}.type
            gson.fromJson<List<Skill>>(file.readText(), type) ?: emptyList()
        } else {
            emptyList()
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun save(file: File, skills: List<Skill>) {
        try {
            file.writeText(gson.toJson(skills))
        } catch (_: Exception) {
        }
    }

    /** Enabled skills folded into one system block, or null when none are on. */
    fun promptFor(skills: List<Skill>): String? {
        val active = skills.filter { it.enabled && it.instructions.isNotBlank() }
        if (active.isEmpty()) return null
        return buildString {
            append("Skills the user has enabled — follow them for this conversation:")
            active.forEach { skill ->
                append("\n\n## ")
                append(skill.name)
                append("\n")
                append(skill.instructions.trim())
            }
        }
    }
}
