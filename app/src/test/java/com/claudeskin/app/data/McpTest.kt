package com.claudeskin.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class McpTest {

    @Test
    fun `parseTools reads names descriptions and input schemas`() {
        val array = JSONArray()
            .put(
                JSONObject()
                    .put("name", "fetch")
                    .put("description", "Fetch a URL")
                    .put(
                        "inputSchema",
                        JSONObject()
                            .put(
                                "properties",
                                JSONObject()
                                    .put("url", JSONObject().put("type", "string"))
                                    .put("raw", JSONObject().put("type", "boolean")),
                            )
                            .put("required", JSONArray().put("url")),
                    ),
            )
            .put(JSONObject().put("description", "no name"))
            .put("not-an-object")

        val tools = Mcp.parseTools(array)

        assertEquals(1, tools.size)
        assertEquals("fetch", tools[0].name)
        assertEquals("Fetch a URL", tools[0].description)
        assertTrue(tools[0].argsHint.contains("url"))
        assertTrue(tools[0].argsHint.contains("raw?"))
        assertTrue(!tools[0].argsHint.contains("url?"))
        assertTrue(tools[0].schema is JSONObject)
    }

    @Test
    fun `parseTools handles missing or empty arrays`() {
        assertEquals(0, Mcp.parseTools(null).size)
        assertEquals(0, Mcp.parseTools(JSONArray()).size)
        assertEquals("no arguments", McpTool("x", "", null).argsHint)
    }

    @Test
    fun `parseRpcBody reads plain JSON and ignores malformed bodies`() {
        val body = Mcp.parseRpcBody("""{"jsonrpc":"2.0","id":1,"result":{"ok":true}}""")
        assertEquals(true, body?.optJSONObject("result")?.optBoolean("ok"))
        assertNull(Mcp.parseRpcBody("not json at all"))
    }

    @Test
    fun `parseRpcBody reads SSE data lines and picks the rpc reply`() {
        val sse = listOf(
            "event: message",
            """data: {"jsonrpc":"2.0","method":"notifications/initialized"}""",
            """data: {"jsonrpc":"2.0","id":7,"result":{"tools":[]}}""",
            "",
        ).joinToString("\n")

        val body = Mcp.parseRpcBody(sse)

        assertEquals(7, body?.optInt("id"))
        assertTrue(body?.has("result") == true)
    }

    @Test
    fun `parseRpcBody surfaces JSON-RPC errors from SSE`() {
        val sse = """data: {"jsonrpc":"2.0","id":3,"error":{"code":-32601,"message":"no such method"}}"""
        val body = Mcp.parseRpcBody(sse)
        assertEquals(-32601, body?.optJSONObject("error")?.optInt("code"))
    }

    @Test
    fun `parseToolResult flattens text content`() {
        val result = JSONObject()
            .put(
                "content",
                JSONArray()
                    .put(JSONObject().put("type", "text").put("text", "line one"))
                    .put(JSONObject().put("type", "text").put("text", "line two"))
                    .put(JSONObject().put("type", "image").put("data", "zzz")),
            )

        val text = Mcp.parseToolResult(result)

        assertTrue(text.contains("line one"))
        assertTrue(text.contains("line two"))
        assertTrue(text.contains("data"))
    }

    @Test(expected = ConnectorException::class)
    fun `parseToolResult throws when the tool reports an error`() {
        Mcp.parseToolResult(
            JSONObject()
                .put("isError", true)
                .put(
                    "content",
                    JSONArray().put(JSONObject().put("type", "text").put("text", "boom")),
                ),
        )
    }

    @Test
    fun `parseToolResult falls back to the raw result when there is no text`() {
        val raw = JSONObject().put("structuredContent", JSONObject().put("count", 2))
        val text = Mcp.parseToolResult(raw)
        assertTrue(text.contains("count"))
    }
}
