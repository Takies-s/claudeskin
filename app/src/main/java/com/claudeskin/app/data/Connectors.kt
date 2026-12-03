package com.claudeskin.app.data

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Connectors ClaudeSkin can attach to a chat with a credential the user owns. */
enum class ConnectorId(val label: String, val blurb: String) {
    GitHub(
        label = "GitHub",
        blurb = "Browse your repos and attach file contents with a personal access token.",
    ),
    GoogleDrive(
        label = "Google Drive",
        blurb = "Pull text files from Drive with an OAuth access token.",
    ),
    Mcp(
        label = "Custom MCP",
        blurb = "Connect any Streamable-HTTP MCP server and call its tools.",
    ),
}

class ConnectorException(message: String) : Exception(message)

data class ConnectorRepo(val fullName: String, val defaultBranch: String, val isPrivate: Boolean)

data class ConnectorEntry(val id: String, val name: String, val isText: Boolean)

/**
 * REST calls for the connectors. Credentials are the user's own (a GitHub PAT or
 * a Google OAuth access token), so every request is a plain authenticated GET.
 */
object Connectors {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    const val GITHUB_API = "https://api.github.com"
    const val DRIVE_API = "https://www.googleapis.com/drive/v3"

    /** True when a GitHub PAT is valid; returns the account login it belongs to. */
    suspend fun githubLogin(pat: String): String {
        val json = getJson("$GITHUB_API/user", authHeader(pat))
        return json.optString("login").ifBlank {
            throw ConnectorException("That token doesn't identify a GitHub account.")
        }
    }

    suspend fun githubRepos(pat: String): List<ConnectorRepo> {
        val array = getJsonArray(
            "$GITHUB_API/user/repos?sort=updated&per_page=100",
            authHeader(pat),
        )
        return parseGithubRepos(array)
    }

    internal fun parseGithubRepos(array: JSONArray): List<ConnectorRepo> = buildList {
        for (i in 0 until array.length()) {
            val repo = array.optJSONObject(i) ?: continue
            val name = repo.optString("full_name")
            if (name.isBlank()) continue
            add(
                ConnectorRepo(
                    fullName = name,
                    defaultBranch = repo.optString("default_branch").ifBlank { "main" },
                    isPrivate = repo.optBoolean("private", false),
                ),
            )
        }
    }

    /** File paths in one repo tree; directories and huge repos are skipped. */
    suspend fun githubTree(pat: String, repo: String, branch: String): List<String> {
        val json = getJson("$GITHUB_API/repos/$repo/git/trees/$branch?recursive=1", authHeader(pat))
        if (json.optBoolean("truncated", false)) {
            throw ConnectorException(
                "That repo is too large to list — attach files by opening them on github.com instead.",
            )
        }
        return parseGithubTree(json.optJSONArray("tree"))
    }

    internal fun parseGithubTree(tree: JSONArray?): List<String> {
        tree ?: return emptyList()
        return buildList {
            for (i in 0 until tree.length()) {
                val entry = tree.optJSONObject(i) ?: continue
                if (entry.optString("type") != "blob") continue
                val path = entry.optString("path")
                if (path.isBlank() || path.split("/").any { it.startsWith(".") }) continue
                if (entry.optLong("size", 0L) > 400_000L) continue
                add(path)
            }
        }
    }

    /** Decoded text of one file, or null when the file isn't text. */
    suspend fun githubFile(pat: String, repo: String, path: String, branch: String): String? {
        val json = getJson(
            "$GITHUB_API/repos/$repo/contents/${encodePath(path)}?ref=$branch",
            authHeader(pat),
        )
        return parseGithubContents(json)
    }

    internal fun parseGithubContents(json: JSONObject): String? {
        val encoding = json.optString("encoding")
        val content = json.optString("content").replace("\n", "")
        if (encoding != "base64" || content.isBlank()) return null
        val bytes = runCatching { java.util.Base64.getMimeDecoder().decode(content) }
            .getOrNull() ?: return null
        val text = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull() ?: return null
        if (text.any { it.code in 0..8 }) return null
        return text
    }

    /** True when a Drive token can list files; returns the account's display name. */
    suspend fun driveUser(token: String): String {
        val json = getJson("$DRIVE_API/about?fields=user", authHeader(token))
        val name = json.optJSONObject("user")?.optString("displayName").orEmpty()
        if (name.isBlank()) throw ConnectorException("That token can't read Google Drive.")
        return name
    }

    suspend fun driveFiles(token: String): List<ConnectorEntry> {
        val url = "$DRIVE_API/files?pageSize=100&orderBy=modifiedByMeTime%20desc" +
            "&fields=files(id%2Cname%2CmimeType)"
        val json = getJson(url, authHeader(token))
        return parseDriveFiles(json.optJSONArray("files"))
    }

    internal fun parseDriveFiles(files: JSONArray?): List<ConnectorEntry> {
        files ?: return emptyList()
        return buildList {
            for (i in 0 until files.length()) {
                val file = files.optJSONObject(i) ?: continue
                val id = file.optString("id")
                val name = file.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    ConnectorEntry(
                        id = id,
                        name = name,
                        isText = file.optString("mimeType") in textDriveMimes,
                    ),
                )
            }
        }
    }

    /** Plain text of a Drive file; binary types are rejected before the call. */
    suspend fun driveFile(token: String, entry: ConnectorEntry): String {
        if (!entry.isText) throw ConnectorException("${entry.name} isn't a text file.")
        val text = getText("$DRIVE_API/files/${entry.id}?alt=media", authHeader(token))
        if (text.any { it.code in 0..8 }) throw ConnectorException("${entry.name} isn't readable text.")
        return text
    }

    private val textDriveMimes = setOf(
        "text/plain",
        "text/csv",
        "text/html",
        "application/json",
        "application/xml",
        "application/x-yaml",
        "application/vnd.google-apps.document",
    )

    private fun authHeader(credential: String) = "Bearer $credential"

    /** Keeps path slashes intact while making the rest URL-safe. */
    private fun encodePath(path: String): String =
        path.split("/").joinToString("/") { segment ->
            java.net.URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }

    private suspend fun getJson(url: String, auth: String): JSONObject =
        withContext(Dispatchers.IO) {
            JSONObject(call(url, auth))
        }

    private suspend fun getJsonArray(url: String, auth: String): JSONArray =
        withContext(Dispatchers.IO) {
            JSONArray(call(url, auth))
        }

    private suspend fun getText(url: String, auth: String): String =
        withContext(Dispatchers.IO) {
            call(url, auth)
        }

    private suspend fun call(url: String, auth: String): String =
        awaitCall(
            Request.Builder()
                .url(url)
                .header("Authorization", auth)
                .header("Accept", "application/json")
                .build(),
        )

    private suspend fun awaitCall(request: Request): String =
        suspendCancellableCoroutine { cont ->
            val call = client.newCall(request)
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: java.io.IOException) {
                        if (cont.isActive) {
                            cont.resumeWithException(ConnectorException(e.message ?: "Couldn't reach the server."))
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        response.use { r ->
                            val body = runCatching { r.body?.string() }.getOrNull().orEmpty()
                            when {
                                r.code == 401 || r.code == 403 ->
                                    cont.resumeWithException(
                                        ConnectorException("The server rejected that credential (HTTP ${r.code})."),
                                    )

                                r.code == 404 ->
                                    cont.resumeWithException(ConnectorException("Not found (HTTP 404)."))

                                !r.isSuccessful ->
                                    cont.resumeWithException(
                                        ConnectorException("HTTP ${r.code} — ${body.take(200)}"),
                                    )

                                else -> if (cont.isActive) cont.resume(body)
                            }
                        }
                    }
                },
            )
            cont.invokeOnCancellation { call.cancel() }
        }
}
