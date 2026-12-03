package com.claudeskin.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenRouterTest {

    @Test
    fun `text only turns use a string content field`() {
        val body = OpenRouter.buildBody(
            model = "anthropic/claude-sonnet-5.5",
            turns = listOf(
                ChatTurn("system", "be brief"),
                ChatTurn("user", "hi"),
            ),
            stream = true,
        )
        assertEquals("anthropic/claude-sonnet-5.5", body.getString("model"))
        assertTrue(body.getBoolean("stream"))
        val messages = body.getJSONArray("messages")
        assertEquals(2, messages.length())
        assertEquals("hi", messages.getJSONObject(1).getString("content"))
    }

    @Test
    fun `images become content parts before the text`() {
        val body = OpenRouter.buildBody(
            model = "m",
            turns = listOf(
                ChatTurn(
                    role = "user",
                    content = "what is this?",
                    imageDataUrls = listOf("data:image/jpeg;base64,AAA"),
                ),
            ),
            stream = false,
        )
        val content = body.getJSONArray("messages").getJSONObject(0).getJSONArray("content")
        assertEquals(2, content.length())
        assertEquals("text", content.getJSONObject(0).getString("type"))
        assertEquals("image_url", content.getJSONObject(1).getString("type"))
        assertEquals(
            "data:image/jpeg;base64,AAA",
            content.getJSONObject(1).getJSONObject("image_url").getString("url"),
        )
    }

    @Test
    fun `image without text omits the text part`() {
        val body = OpenRouter.buildBody(
            model = "m",
            turns = listOf(ChatTurn("user", "", listOf("data:image/png;base64,BBB"))),
            stream = false,
        )
        val content = body.getJSONArray("messages").getJSONObject(0).getJSONArray("content")
        assertEquals(1, content.length())
        assertEquals("image_url", content.getJSONObject(0).getString("type"))
    }

    @Test
    fun `display code keeps http status and upstream code`() {
        val error = OpenRouterException(httpCode = 404, upstreamCode = "model_not_found")
        assertEquals("HTTP 404 · model_not_found", error.displayCode())
    }

    @Test
    fun `display code drops duplicated status`() {
        val error = OpenRouterException(httpCode = 429, upstreamCode = "429")
        assertEquals("HTTP 429", error.displayCode())
    }

    @Test
    fun `network failure renders as NETWORK`() {
        val error = OpenRouterException(message = "timeout")
        assertEquals("NETWORK", error.displayCode())
        assertEquals("NETWORK — timeout", error.displayCode() + " — " + error.displayDetail())
    }

    @Test
    fun `provider name is appended to detail`() {
        val error = OpenRouterException(
            httpCode = 503,
            upstreamCode = "provider_down",
            providerName = "Together",
            message = "No available providers",
        )
        assertEquals("No available providers · Together", error.displayDetail())
        assertFalse(error.displayCode().contains("Together"))
    }

    @Test
    fun `empty body error is still readable`() {
        val json = JSONObject("""{"error":{"code":402,"message":"Insufficient credits"}}""")
        assertTrue(json.getJSONObject("error").getString("message").contains("credits"))
    }

    @Test
    fun effortIsSentOnlyWhenSet() {
        val turns = listOf(ChatTurn(role = "user", content = "hi"))
        val plain = OpenRouter.buildBody("m", turns, stream = true)
        assertFalse(plain.has("reasoning"))

        val high = OpenRouter.buildBody("m", turns, stream = true, effort = "high")
        assertEquals("high", high.getJSONObject("reasoning").getString("effort"))
    }
}
