package com.claudeskin.app.data

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class McpTool(
    val name: String,
    val description: String,
    val schema: JSONObject?,
) {
    /** Compact hint of expected arguments, e.g. "url, raw?" for a fetch tool. */
    val argsHint: String
        get() {
            val props = schema?.optJSONObject("properties")
            if (props == null || props.length() == 0) return "no arguments"
            val required = schema?.optJSONArray("required")
            return props.keys().asSequence().joinToString(", ") { key ->
                val isRequired = required?.let { r ->
                    (0 until r.length()).any { r.optString(it) == key }
                } ?: false
                if (isRequired) key else "$key?"
            }
        }
}

/**
 * Minimal MCP client over the Streamable HTTP transport: JSON-RPC POSTs, a
 * server-assigned `mcp-session-id`, and replies that may be plain JSON or SSE.
 * Enough to list tools and call them so results can be attached to a message.
 */
object Mcp {

    const val PROTOCOL_VERSION = "2025-03-26"
    private val JSON = "application/json".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    data class Session(val id: String?, val serverName: String)

    /** Opens a session and returns the server's tool list. */
    suspend fun listTools(url: String, bearer: String): Pair<Session, List<McpTool>> {
        val session = initialize(url, bearer)
        val toolsJson = rpc(
            url,
            bearer,
            session.id,
            "tools/list",
            JSONObject(),
        ) ?: throw ConnectorException("The server returned no result for tools/list.")
        return session to parseTools(toolsJson.optJSONArray("tools"))
    }

    internal fun parseTools(array: JSONArray?): List<McpTool> {
        array ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val tool = array.optJSONObject(i) ?: continue
                val name = tool.optString("name")
                if (name.isBlank()) continue
                add(
                    McpTool(
                        name = name,
                        description = tool.optString("description"),
                        schema = tool.optJSONObject("inputSchema"),
                    ),
                )
            }
        }
    }

    /** Calls a tool and flattens its text content into one string. */
    suspend fun callTool(
        url: String,
        bearer: String,
        sessionId: String?,
        tool: McpTool,
        arguments: JSONObject,
    ): String {
        val result = try {
            rpc(url, bearer, sessionId, "tools/call", JSONObject().apply {
                put("name", tool.name)
                put("arguments", arguments)
            }) ?: throw ConnectorException("The server returned no result for ${tool.name}.")
        } catch (e: ConnectorException) {
            if (e.message?.contains("404") == true && sessionId != null) {
                val fresh = initialize(url, bearer)
                rpc(url, bearer, fresh.id, "tools/call", JSONObject().apply {
                    put("name", tool.name)
                    put("arguments", arguments)
                }) ?: throw ConnectorException("The server returned no result for ${tool.name}.")
            } else {
                throw e
            }
        }
        return parseToolResult(result)
    }

    internal fun parseToolResult(result: JSONObject): String {
        if (result.optBoolean("isError", false)) {
            val text = result.optJSONArray("content")
                ?.let { content -> (0 until content.length()).mapNotNull { c ->
                    content.optJSONObject(c)?.takeIf { it.optString("type") == "text" }?.optString("text")
                } }
            throw ConnectorException(text?.joinToString("\n")?.ifBlank { null } ?: "The tool reported an error.")
        }
        val parts = result.optJSONArray("content") ?: return result.toString()
        val text = (0 until parts.length()).mapNotNull { c ->
            val part = parts.optJSONObject(c) ?: return@mapNotNull null
            when (part.optString("type")) {
                "text" -> part.optString("text")
                else -> part.toString()
            }
        }
        val joined = text.joinToString("\n").trim()
        return joined.ifBlank { result.toString() }
    }

    private suspend fun initialize(url: String, bearer: String): Session {
        val response = rpcWithSession(url, bearer, null, "initialize", JSONObject().apply {
            put("protocolVersion", PROTOCOL_VERSION)
            put("capabilities", JSONObject())
            put("clientInfo", JSONObject().put("name", "ClaudeSkin").put("version", "2.3"))
        }) ?: throw ConnectorException("The MCP server didn't answer the initialize handshake.")
        val session = Session(
            id = response.second?.ifBlank { null },
            serverName = response.first?.optJSONObject("serverInfo")?.optString("serverName")
                ?.ifBlank { null } ?: "MCP server",
        )
        runCatching {
            post(url, bearer, session.id, JSONObject().apply {
                put("jsonrpc", "2.0")
                put("method", "notifications/initialized")
            })
        }
        return session
    }

    private suspend fun rpc(
        url: String,
        bearer: String,
        sessionId: String?,
        method: String,
        params: JSONObject,
    ): JSONObject? =
        rpcWithSession(url, bearer, sessionId, method, params).first

    /** Returns (result, mcp-session-id response header). */
    private suspend fun rpcWithSession(
        url: String,
        bearer: String,
        sessionId: String?,
        method: String,
        params: JSONObject,
    ): Pair<JSONObject?, String?> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", method.hashCode())
            put("method", method)
            put("params", params)
        }
        val (bodyText, responseSession) = post(url, bearer, sessionId, body, wantSession = true)
        val json = parseRpcBody(bodyText)
            ?: throw ConnectorException("Couldn't parse the server's response.")
        if (json.has("error")) {
            val error = json.optJSONObject("error") ?: JSONObject()
            throw ConnectorException(
                "MCP ${error.optInt("code", 0)}: ${error.optString("message").ifBlank { "server error" }}",
            )
        }
        json.optJSONObject("result") to responseSession
    }

    /** Extracts the JSON-RPC payload whether the server replied with JSON or SSE. */
    internal fun parseRpcBody(bodyText: String): JSONObject? {
        val trimmed = bodyText.trim()
        if (trimmed.startsWith("{")) return runCatching { JSONObject(trimmed) }.getOrNull()
        // SSE: take the data: line whose id matches the last request we care about,
        // falling back to the last data line that holds a JSON object.
        val lines = trimmed.lines().filter { it.startsWith("data:") }
        for (line in lines.reversed()) {
            val candidate = line.removePrefix("data:").trim()
            if (candidate.startsWith("{")) {
                val json = runCatching { JSONObject(candidate) }.getOrNull() ?: continue
                if (json.has("result") || json.has("error")) return json
            }
        }
        return null
    }

    private suspend fun post(
        url: String,
        bearer: String,
        sessionId: String?,
        body: JSONObject,
        wantSession: Boolean = false,
    ): Pair<String, String?> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .post(body.toString().toRequestBody(JSON))
            .header("Accept", "application/json, text/event-stream")
            .header("MCP-Protocol-Version", PROTOCOL_VERSION)
            .apply {
                if (bearer.isNotBlank()) header("Authorization", "Bearer $bearer")
                if (sessionId != null) header("mcp-session-id", sessionId)
            }
            .build()
        val (text, response) = await(request)
        if (response.code == 404 && sessionId != null) {
            throw ConnectorException("HTTP 404 — that session expired.")
        }
        if (!response.isSuccessful && text.isBlank()) {
            throw ConnectorException("HTTP ${response.code} from the MCP server.")
        }
        text to (if (wantSession) response.header("mcp-session-id") else null)
    }

    private suspend fun await(request: Request): Pair<String, Response> =
        suspendCancellableCoroutine { cont ->
            val call = client.newCall(request)
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: java.io.IOException) {
                        if (cont.isActive) {
                            cont.resumeWithException(ConnectorException(e.message ?: "Couldn't reach the MCP server."))
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val bodyText = runCatching { response.body?.string() }.getOrNull().orEmpty()
                        if (response.isSuccessful) {
                            if (cont.isActive) cont.resume(bodyText to response)
                        } else {
                            response.close()
                            if (cont.isActive) {
                                cont.resumeWithException(
                                    ConnectorException(
                                        if (bodyText.isBlank()) "HTTP ${response.code} from the MCP server."
                                        else "HTTP ${response.code} — ${bodyText.take(200)}",
                                    ),
                                )
                            }
                        }
                    }
                },
            )
            cont.invokeOnCancellation { call.cancel() }
        }
}
