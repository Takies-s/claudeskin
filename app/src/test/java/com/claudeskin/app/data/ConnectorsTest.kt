package com.claudeskin.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectorsTest {

    @Test
    fun `github repo list keeps full name default branch and visibility`() {
        val array = JSONArray(
            """[
            {"full_name":"takies/claudeskin","default_branch":"master","private":false},
            {"full_name":"takies/secret","default_branch":"main","private":true},
            {"full_name":"a/b","default_branch":"","private":false}
        ]""",
        )
        val repos = Connectors.parseGithubRepos(array)
        assertEquals(3, repos.size)
        assertEquals("takies/claudeskin", repos[0].fullName)
        assertEquals("master", repos[0].defaultBranch)
        assertFalse(repos[0].isPrivate)
        assertEquals("takies/secret", repos[1].fullName)
        assertEquals("main", repos[1].defaultBranch)
        assertTrue(repos[1].isPrivate)
    }

    @Test
    fun `github tree keeps blobs and skips hidden files and big files`() {
        val tree = JSONArray(
            """[
            {"type":"blob","path":"app/build.gradle.kts","size":100},
            {"type":"tree","path":"app"},
            {"type":"blob","path":".github/workflows/ci.yml","size":10},
            {"type":"blob","path":"src/keep/File.kt","size":10},
            {"type":"blob","path":"assets/video.mp4","size":900000}
        ]""",
        )
        val paths = Connectors.parseGithubTree(tree)
        assertEquals(listOf("app/build.gradle.kts", "src/keep/File.kt"), paths)
        assertEquals(emptyList<String>(), Connectors.parseGithubTree(null))
    }

    @Test
    fun `github contents decodes base64 text and rejects binary`() {
        val text = "fun main() {\n    println(\"hi\")\n}\n"
        val encoded = java.util.Base64.getEncoder().encodeToString(
            text.toByteArray(Charsets.UTF_8),
        )
        val decoded = Connectors.parseGithubContents(
            JSONObject().put("encoding", "base64").put("content", encoded),
        )
        assertEquals(text, decoded)

        val binary = Connectors.parseGithubContents(
            JSONObject()
                .put("encoding", "base64")
                .put(
                    "content",
                    java.util.Base64.getEncoder().encodeToString(byteArrayOf(0, 1, 2, 3)),
                ),
        )
        assertNull(binary)
        assertNull(
            Connectors.parseGithubContents(JSONObject().put("encoding", "none").put("content", "x")),
        )
    }

    @Test
    fun `drive file list flags which entries are text`() {
        val files = JSONArray(
            """[
            {"id":"1","name":"notes.md","mimeType":"text/plain"},
            {"id":"2","name":"photo.jpg","mimeType":"image/jpeg"},
            {"id":"3","name":"Report","mimeType":"application/vnd.google-apps.document"},
            {"id":"","name":"orphan","mimeType":"text/plain"}
        ]""",
        )
        val entries = Connectors.parseDriveFiles(files)
        assertEquals(3, entries.size)
        assertTrue(entries[0].isText)
        assertFalse(entries[1].isText)
        assertTrue(entries[2].isText)
    }
}
