package com.claudeskin.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderTest {

    @Test
    fun `every provider has a usable default and key policy`() {
        Provider.entries.forEach { provider ->
            if (!provider.allowsCustomBaseUrl) {
                assertTrue("${provider.id} needs a base URL", provider.defaultBaseUrl.startsWith("http"))
            }
            if (provider != Provider.Custom) {
                assertTrue("${provider.id} needs a default model", provider.defaultModel.isNotBlank())
            }
        }
        assertTrue(Provider.OpenRouter.billsAccount)
        assertFalse(Provider.Anthropic.billsAccount)
        assertFalse(Provider.Ollama.requiresKey)
        assertEquals(Provider.OpenRouter, Provider.fromId("openrouter"))
        assertEquals(Provider.OpenRouter, Provider.fromId("nonsense"))
    }

    @Test
    fun `anthropic body folds system turns and lifts images into base64 blocks`() {
        val body = OpenRouter.buildAnthropicBody(
            model = "claude-sonnet-4-5",
            turns = listOf(
                ChatTurn("system", "be brief"),
                ChatTurn("user", "what is this?", listOf("data:image/png;base64,QUJD")),
                ChatTurn("assistant", "a cat"),
                ChatTurn("user", "and this?"),
            ),
            stream = true,
        )
        assertEquals("be brief", body.getString("system"))
        assertTrue(body.getBoolean("stream"))
        assertTrue(body.getInt("max_tokens") > 1000)
        val messages = body.getJSONArray("messages")
        assertEquals(3, messages.length())

        val first = messages.getJSONObject(0)
        assertEquals("user", first.getString("role"))
        val blocks = first.getJSONArray("content")
        assertEquals(2, blocks.length())
        assertEquals("image", blocks.getJSONObject(0).getString("type"))
        val source = blocks.getJSONObject(0).getJSONObject("source")
        assertEquals("base64", source.getString("type"))
        assertEquals("image/png", source.getString("media_type"))
        assertEquals("QUJD", source.getString("data"))
        assertEquals("text", blocks.getJSONObject(1).getString("type"))

        assertEquals("assistant", messages.getJSONObject(1).getString("role"))
    }

    @Test
    fun `anthropic body skips malformed images instead of sending nothing`() {
        val body = OpenRouter.buildAnthropicBody(
            model = "m",
            turns = listOf(ChatTurn("user", "hi", listOf("not-a-data-url"))),
            stream = false,
        )
        val blocks = body.getJSONArray("messages").getJSONObject(0).getJSONArray("content")
        assertEquals(1, blocks.length())
        assertEquals("text", blocks.getJSONObject(0).getString("type"))
    }

    @Test
    fun `openrouter catalog keeps prices per million and free flags`() {
        val json = """
            {"data":[
              {"id":"anthropic/claude-sonnet-5.5","name":"Anthropic: Claude Sonnet 5.5",
               "context_length":200000,"pricing":{"prompt":"0.000003","completion":"0.000015"},
               "architecture":{"input_modalities":["text","image"],"output_modalities":["text"]}},
              {"id":"meta/llama-free","name":"Meta: Llama Free","context_length":131072,
               "pricing":{"prompt":"0","completion":"0"},
               "architecture":{"input_modalities":["text"],"output_modalities":["text"]}},
              {"id":"image/only","name":"Image only","pricing":{"prompt":"0"},
               "architecture":{"input_modalities":["text"],"output_modalities":["image"]}},
              {"id":"skipped:batch","name":"Batch"}
            ]}
        """.trimIndent()
        val models = OpenRouter.parseModels(json, Provider.OpenRouter)
        assertEquals(2, models.size)

        val paid = models.first { it.id.startsWith("anthropic/") }
        assertEquals(3.0, paid.promptPerMillion!!, 0.0001)
        assertEquals(15.0, paid.completionPerMillion!!, 0.0001)
        assertTrue(paid.isPaid)
        assertTrue(paid.supportsImages)
        assertEquals("$3 in · $15 out", paid.priceLabel)
        assertEquals(200000, paid.contextLength)

        val free = models.first { it.id == "meta/llama-free" }
        assertTrue(free.isFree)
        assertFalse(free.isPaid)
        assertEquals("Free", free.priceLabel)
    }

    @Test
    fun `generic catalogs fall back to provider label and context_window`() {
        val json = """
            {"data":[
              {"id":"llama-3.3-70b-versatile","context_window":131072,"owned_by":"Meta"},
              {"id":"gpt-4o","context_length":128000,"owned_by":"system"}
            ]}
        """.trimIndent()
        val models = OpenRouter.parseModels(json, Provider.Groq)
        assertEquals(2, models.size)
        assertEquals("Groq", models.first().provider)
        assertEquals(131072, models.first().contextLength)
        assertNull(models.first().priceLabel)
        assertTrue(models.first().isPaid)
    }

    @Test
    fun `anthropic catalog reads display names and never claims a price`() {
        val json = """
            {"data":[
              {"id":"claude-sonnet-4-5","display_name":"Claude Sonnet 4.5","type":"model"}
            ]}
        """.trimIndent()
        val models = OpenRouter.parseModels(json, Provider.Anthropic)
        assertEquals(1, models.size)
        assertEquals("Claude Sonnet 4.5", models.first().name)
        assertEquals("Anthropic", models.first().provider)
        assertNull(models.first().priceLabel)
    }

    @Test
    fun `effort is only attached for providers that understand it`() {
        val withEffort = OpenRouter.buildBody("m", listOf(ChatTurn("user", "hi")), true, "high")
        assertEquals("high", withEffort.getJSONObject("reasoning").getString("effort"))

        val plain = OpenRouter.buildBody("m", listOf(ChatTurn("user", "hi")), true)
        assertFalse(plain.has("reasoning"))
    }

    @Test
    fun `error envelope keeps http code and upstream reason`() {
        val error = OpenRouter.errorFromBody(
            JSONObject()
                .put(
                    "error",
                    JSONObject()
                        .put("message", "No auth credentials found")
                        .put("code", 401),
                )
                .toString(),
            401,
        )
        assertEquals("HTTP 401", error.displayCode())
        assertEquals("No auth credentials found", error.displayDetail())
    }

    @Test
    fun `price labels avoid trailing zeros`() {
        val cheap = ProviderModel(
            id = "x",
            name = "x",
            provider = "p",
            isFree = false,
            promptPerMillion = 0.27,
            completionPerMillion = 1.1,
        )
        assertEquals("$0.27 in · $1.1 out", cheap.priceLabel)

        val flat = ProviderModel(
            id = "y",
            name = "y",
            provider = "p",
            isFree = false,
            promptPerMillion = 2.0,
        )
        assertEquals("$2 per M", flat.priceLabel)
    }

    @Test
    fun `catalog-less providers are flagged so the app skips the models call`() {
        assertTrue(Provider.OpenRouter.hasModelCatalog)
        assertFalse(Provider.Perplexity.hasModelCatalog)
        assertTrue(Provider.entries.all { it != Provider.Perplexity || it.defaultBaseUrl.startsWith("https://api.perplexity.ai") })
    }
}
