package com.claudeskin.app.data

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * A failure from a model API. Keeps the transport status, the upstream/provider
 * error code and the provider name so the UI can show something more useful
 * than a silent failure.
 */
class OpenRouterException(
    val httpCode: Int? = null,
    val upstreamCode: String? = null,
    val providerName: String? = null,
    override val message: String = "Request failed",
) : IOException(message) {

    /** e.g. "HTTP 404 · model_not_found", "HTTP 429", "NETWORK". */
    fun displayCode(): String {
        val http = httpCode ?: upstreamCode?.toIntOrNull()?.takeIf { it in 100..599 }
        val rest = upstreamCode?.takeIf { it.isNotBlank() && it != http?.toString() }
        return buildString {
            if (http != null) append("HTTP ").append(http)
            if (rest != null) {
                if (isNotEmpty()) append(" · ")
                append(rest)
            }
            if (isEmpty()) append("NETWORK")
        }
    }

    fun displayDetail(): String = buildString {
        append(message.ifBlank { "The provider did not return a response." })
        if (!providerName.isNullOrBlank()) {
            append(" · ")
            append(providerName)
        }
    }
}

/** One turn sent upstream, optionally carrying image data URLs. */
data class ChatTurn(
    val role: String,
    val content: String,
    val imageDataUrls: List<String> = emptyList(),
)

/**
 * Transport for every provider ClaudeSkin supports: the OpenAI chat-completions
 * shape for everything except Anthropic, which uses its own Messages API. Both
 * stream over SSE and both funnel failures through [OpenRouterException].
 */
object OpenRouter {
    /** Kept as a stable default so saved settings keep working. */
    const val BASE_URL = "https://openrouter.ai/api/v1"
    const val DEFAULT_MODEL = OPENROUTER_DEFAULT_MODEL
    private const val ANTHROPIC_VERSION = "2023-06-01"
    private const val ANTHROPIC_MAX_TOKENS = 8192

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    interface StreamCallback {
        fun onToken(token: String)
        fun onComplete()
        fun onError(error: Exception)
    }

    private fun codeOf(value: Any?): String? = when (value) {
        is Number -> value.toString()
        is String -> value.trim().takeIf { it.isNotEmpty() && it != "null" }
        else -> null
    }

    private fun providerOf(error: JSONObject?): String? {
        if (error == null) return null
        val metadata = error.optJSONObject("metadata")
        return sequenceOf(
            metadata?.optString("provider_name"),
            error.optString("provider_name"),
            error.optString("provider"),
        ).firstOrNull { !it.isNullOrBlank() }
    }

    /** Parses an error envelope, keeping both HTTP and upstream codes. */
    internal fun errorFromBody(bodyText: String, httpCode: Int?): OpenRouterException {
        var message = "Request failed"
        var code: String? = null
        var provider: String? = null
        try {
            val json = JSONObject(bodyText)
            val error = json.optJSONObject("error")
            if (error != null) {
                message = error.optString("message").ifBlank { message }
                code = codeOf(error.opt("code"))
                provider = providerOf(error)
            } else {
                message = json.optString("message").ifBlank { message }
                code = codeOf(json.opt("code"))
            }
        } catch (_: Exception) {
            if (bodyText.isNotBlank() && bodyText.length < 400) {
                message = bodyText.trim()
            }
        }
        if (code == httpCode?.toString()) code = null
        return OpenRouterException(httpCode, code, provider, message)
    }

    /** Builds the OpenAI-compatible request body; images become content parts. */
    internal fun buildBody(
        model: String,
        turns: List<ChatTurn>,
        stream: Boolean,
        effort: String? = null,
    ): JSONObject =
        JSONObject().apply {
            put("model", model)
            put("stream", stream)
            if (!effort.isNullOrBlank()) {
                put("reasoning", JSONObject().put("effort", effort))
            }
            put("messages", JSONArray().apply {
                turns.forEach { turn ->
                    put(JSONObject().apply {
                        put("role", turn.role)
                        if (turn.imageDataUrls.isEmpty()) {
                            put("content", turn.content)
                        } else {
                            put("content", JSONArray().apply {
                                if (turn.content.isNotBlank()) {
                                    put(JSONObject().apply {
                                        put("type", "text")
                                        put("text", turn.content)
                                    })
                                }
                                turn.imageDataUrls.forEach { url ->
                                    put(JSONObject().apply {
                                        put("type", "image_url")
                                        put("image_url", JSONObject().put("url", url))
                                    })
                                }
                            })
                        }
                    })
                }
            })
        }

    /**
     * Anthropic's Messages API wants typed content blocks and base64 image
     * sources, and has no system-role messages, so those fold into `system`.
     */
    internal fun buildAnthropicBody(
        model: String,
        turns: List<ChatTurn>,
        stream: Boolean,
    ): JSONObject =
        JSONObject().apply {
            put("model", model)
            put("max_tokens", ANTHROPIC_MAX_TOKENS)
            put("stream", stream)
            val system = turns.filter { it.role == "system" }
                .mapNotNull { it.content.takeIf(String::isNotBlank) }
                .joinToString("\n\n")
            if (system.isNotBlank()) put("system", system)
            put("messages", JSONArray().apply {
                turns.filter { it.role != "system" }.forEach { turn ->
                    put(JSONObject().apply {
                        put("role", if (turn.role == "assistant") "assistant" else "user")
                        put("content", JSONArray().apply {
                            turn.imageDataUrls.forEach { url ->
                                imageBlock(url)?.let { put(it) }
                            }
                            if (turn.content.isNotBlank()) {
                                put(JSONObject().apply {
                                    put("type", "text")
                                    put("text", turn.content)
                                })
                            }
                        })
                    })
                }
            })
        }

    private fun imageBlock(dataUrl: String): JSONObject? {
        val marker = ";base64,"
        val index = dataUrl.indexOf(marker)
        if (index <= 0) return null
        val mediaType = dataUrl.substringAfter("data:").substringBefore(";").ifBlank { "image/jpeg" }
        val data = dataUrl.substring(index + marker.length)
        if (data.isBlank()) return null
        return JSONObject().apply {
            put("type", "image")
            put(
                "source",
                JSONObject().apply {
                    put("type", "base64")
                    put("media_type", mediaType)
                    put("data", data)
                },
            )
        }
    }

    fun streamChat(
        apiKey: String,
        model: String,
        turns: List<ChatTurn>,
        callback: StreamCallback,
        effort: String? = null,
        provider: Provider = Provider.OpenRouter,
        baseUrl: String = "",
    ): Call {
        val url = baseUrl.ifBlank { provider.defaultBaseUrl }.trimEnd('/')
        return if (provider.style == ApiStyle.Anthropic) {
            streamAnthropic(apiKey, url, model, turns, callback)
        } else {
            streamOpenAi(apiKey, url, model, turns, callback, effort, provider)
        }
    }

    private fun streamOpenAi(
        apiKey: String,
        baseUrl: String,
        model: String,
        turns: List<ChatTurn>,
        callback: StreamCallback,
        effort: String?,
        provider: Provider,
    ): Call {
        val effectiveEffort = effort?.takeIf { provider.supportsEffort }
        val bodyString = buildBody(model, turns, stream = true, effort = effectiveEffort).toString()

        val request = Request.Builder()
            .url(baseUrl + "/chat/completions")
            .post(bodyString.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .apply {
                if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey")
                if (provider.isOpenRouter) {
                    header("HTTP-Referer", "https://github.com/claudeskin/claudeskin")
                    header("X-Title", "ClaudeSkin")
                }
            }
            .build()

        return enqueueStream(request, provider, callback) { json, emit, fail ->
            val choices = json.optJSONArray("choices") ?: return@enqueueStream true
            if (choices.length() == 0) return@enqueueStream true
            val choice = choices.getJSONObject(0)
            if (choice.optString("finish_reason") == "error") {
                fail(
                    OpenRouterException(
                        httpCode = null,
                        upstreamCode = "provider_error",
                        message = "The provider stopped the response with an error.",
                    ),
                )
                return@enqueueStream false
            }
            val delta = choice.optJSONObject("delta") ?: return@enqueueStream true
            val content = delta.optString("content")
            if (content.isNotEmpty()) emit(content)
            true
        }
    }

    private fun streamAnthropic(
        apiKey: String,
        baseUrl: String,
        model: String,
        turns: List<ChatTurn>,
        callback: StreamCallback,
    ): Call {
        val bodyString = buildAnthropicBody(model, turns, stream = true).toString()
        val request = Request.Builder()
            .url("$baseUrl/messages")
            .post(bodyString.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .apply {
                if (apiKey.isNotBlank()) {
                    header("x-api-key", apiKey)
                    header("Authorization", "Bearer $apiKey")
                }
                header("anthropic-version", ANTHROPIC_VERSION)
            }
            .build()

        return enqueueStream(request, Provider.Anthropic, callback) { json, emit, fail ->
            when (json.optString("type")) {
                "content_block_delta" -> {
                    val delta = json.optJSONObject("delta")
                    val text = delta?.optString("text").orEmpty()
                    if (text.isNotEmpty()) emit(text)
                }
                "content_block_start" -> {
                    val block = json.optJSONObject("content_block")
                    val text = block?.optString("text").orEmpty()
                    if (text.isNotEmpty()) emit(text)
                }
                "error" -> {
                    fail(errorFromBody(json.toString(), null))
                    return@enqueueStream false
                }
            }
            true
        }
    }

    /**
     * Shared SSE reader. [handler] returns false to stop reading, and gets an
     * emit callback plus a fail callback for upstream errors inside the stream.
     */
    private fun enqueueStream(
        request: Request,
        provider: Provider,
        callback: StreamCallback,
        handler: (JSONObject, (String) -> Unit, (Exception) -> Unit) -> Boolean,
    ): Call {
        val call = client.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback.onError(
                    if (e is OpenRouterException) e
                    else OpenRouterException(
                        httpCode = null,
                        upstreamCode = null,
                        providerName = null,
                        message = e.message ?: "Could not reach ${provider.label}.",
                    ),
                )
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { r ->
                    if (r.code != 200) {
                        val bodyText = try {
                            r.body?.string() ?: ""
                        } catch (_: Exception) {
                            ""
                        }
                        callback.onError(errorFromBody(bodyText, r.code))
                        return@use
                    }
                    val source = r.body?.source()
                    if (source == null) {
                        callback.onError(
                            OpenRouterException(
                                httpCode = 200,
                                upstreamCode = "empty_response",
                                message = "${provider.label} returned an empty response.",
                            ),
                        )
                        return@use
                    }
                    var failed = false
                    val emit: (String) -> Unit = { callback.onToken(it) }
                    val fail: (Exception) -> Unit = {
                        failed = true
                        callback.onError(it)
                    }
                    try {
                        while (!source.exhausted()) {
                            val line = source.readUtf8Line() ?: break
                            val trimmed = line.trim()
                            if (trimmed.isEmpty() || !trimmed.startsWith("data:")) continue
                            val data = trimmed.removePrefix("data:").trim()
                            if (data == "[DONE]") break
                            val json = try {
                                JSONObject(data)
                            } catch (_: Exception) {
                                continue // malformed keep-alive / partial chunk
                            }
                            if (json.has("error") && json.optJSONObject("error") != null) {
                                fail(errorFromBody(json.toString(), null))
                                break
                            }
                            if (!handler(json, emit, fail)) break
                        }
                    } catch (e: Exception) {
                        fail(
                            if (e is OpenRouterException) e
                            else OpenRouterException(
                                httpCode = null,
                                upstreamCode = "stream_interrupted",
                                message = e.message ?: "The response stream was interrupted.",
                            ),
                        )
                    }
                    if (!failed) callback.onComplete()
                }
            }
        })
        return call
    }

    suspend fun fetchModels(
        apiKey: String,
        provider: Provider = Provider.OpenRouter,
        baseUrl: String = "",
    ): List<ProviderModel> {
        val url = baseUrl.ifBlank { provider.defaultBaseUrl }.trimEnd('/') + "/models"
        val request = Request.Builder()
            .url(url)
            .apply {
                when {
                    provider.style == ApiStyle.Anthropic -> {
                        if (apiKey.isNotBlank()) {
                            header("x-api-key", apiKey)
                            header("Authorization", "Bearer $apiKey")
                        }
                        header("anthropic-version", ANTHROPIC_VERSION)
                    }
                    apiKey.isNotBlank() -> header("Authorization", "Bearer $apiKey")
                }
            }
            .build()
        val models = suspendCancellableCoroutine<List<ProviderModel>> { cont ->
            val call = client.newCall(request)
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    cont.resumeWithException(
                        OpenRouterException(
                            httpCode = null,
                            upstreamCode = null,
                            message = e.message ?: "Could not reach ${provider.label}.",
                        ),
                    )
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { r ->
                        val bodyText = try {
                            r.body?.string() ?: "{}"
                        } catch (_: Exception) {
                            "{}"
                        }
                        if (r.code != 200) {
                            cont.resumeWithException(errorFromBody(bodyText, r.code))
                            return@use
                        }
                        try {
                            cont.resume(parseModels(bodyText, provider))
                        } catch (e: Exception) {
                            cont.resumeWithException(e)
                        }
                    }
                }
            })
            cont.invokeOnCancellation { call.cancel() }
        }
        return models
    }

    internal fun parseModels(bodyText: String, provider: Provider): List<ProviderModel> {
        val json = JSONObject(bodyText)
        val data = json.optJSONArray("data") ?: json.optJSONArray("models") ?: JSONArray()
        val result = mutableListOf<ProviderModel>()
        for (i in 0 until data.length()) {
            val m = data.optJSONObject(i) ?: continue
            val id = m.optString("id").ifBlank { m.optString("name") }
            if (id.isBlank() || id.endsWith(":batch")) continue
            if (provider.style == ApiStyle.Anthropic) {
                val name = m.optString("display_name").ifBlank { id }
                result.add(
                    ProviderModel(
                        id = id,
                        name = name,
                        provider = provider.label,
                        contextLength = null,
                        isFree = false,
                        supportsImages = true,
                    ),
                )
                continue
            }
            val architecture = m.optJSONObject("architecture")
            val inputModalities = architecture?.optJSONArray("input_modalities")
            val acceptsImages = inputModalities != null &&
                (0 until inputModalities.length()).any {
                    inputModalities.optString(it).equals("image", ignoreCase = true)
                }
            val outputModalities = architecture?.optJSONArray("output_modalities")
            val producesText = outputModalities == null ||
                (0 until outputModalities.length()).any {
                    outputModalities.optString(it).equals("text", ignoreCase = true)
                }
            if (!producesText) continue
            val name = m.optString("name").ifBlank { id }
            val owner = m.optString("owned_by").takeIf { it.isNotBlank() && it != "system" }
            val providerName = if (provider.isOpenRouter) {
                owner ?: name.substringBefore(": ")
                    .takeIf { it != name }
                    ?.trim()
                    ?: id.substringBefore("/").ifBlank { "openrouter" }
            } else {
                provider.label
            }
            val pricing = m.optJSONObject("pricing")
            val promptPrice = pricing?.optString("prompt")?.toDoubleOrNull()
            val completionPrice = pricing?.optString("completion")?.toDoubleOrNull()
            val perMillion = { value: Double? -> value?.times(1_000_000.0) }
            val reasoningEfforts = { model: JSONObject ->
                val efforts = model.optJSONObject("reasoning")?.optJSONArray("supported_efforts")
                (0 until (efforts?.length() ?: 0))
                    .mapNotNull { efforts!!.optString(it).takeIf { e -> e.isNotBlank() } }
            }
            val contextLength = when {
                m.has("context_length") -> m.optInt("context_length")
                m.has("context_window") -> m.optInt("context_window")
                m.has("max_context_length") -> m.optInt("max_context_length")
                else -> null
            }?.takeIf { it > 0 }
            result.add(
                ProviderModel(
                    id = id,
                    name = name,
                    provider = providerName,
                    contextLength = contextLength,
                    isFree = promptPrice == 0.0 && (completionPrice == null || completionPrice == 0.0),
                    supportsImages = acceptsImages,
                    promptPerMillion = perMillion(promptPrice),
                    completionPerMillion = perMillion(completionPrice),
                    supportedEfforts = reasoningEfforts(m),
                    defaultEffort = m.optJSONObject("reasoning")?.optString("default_effort")
                        ?.takeIf { it.isNotBlank() },
                ),
            )
        }
        return result
    }
}
