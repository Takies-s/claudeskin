package com.claudeskin.app.data

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * A failure from OpenRouter. Keeps the transport status, the upstream/provider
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

object OpenRouter {
    const val BASE_URL = "https://openrouter.ai/api/v1"
    const val DEFAULT_MODEL = "anthropic/claude-sonnet-5.5"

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

    /** Parses an OpenRouter error envelope, keeping both HTTP and upstream codes. */
    private fun errorFromBody(bodyText: String, httpCode: Int?): OpenRouterException {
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

    fun streamChat(
        apiKey: String,
        model: String,
        turns: List<ChatTurn>,
        callback: StreamCallback,
        effort: String? = null,
    ): Call {
        val bodyString = buildBody(model, turns, stream = true, effort = effort).toString()

        val request = Request.Builder()
            .url(BASE_URL + "/chat/completions")
            .post(RequestBody.create("application/json; charset=utf-8".toMediaType(), bodyString))
            .header("Authorization", "Bearer $apiKey")
            .header("HTTP-Referer", "https://github.com/claudeskin/claudeskin")
            .header("X-Title", "ClaudeSkin")
            .build()

        val call = client.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback.onError(
                    if (e is OpenRouterException) e
                    else OpenRouterException(
                        httpCode = null,
                        upstreamCode = null,
                        providerName = null,
                        message = e.message ?: "Could not connect to OpenRouter.",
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
                                message = "OpenRouter returned an empty response.",
                            ),
                        )
                        return@use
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
                            if (json.has("error")) {
                                callback.onError(errorFromBody(json.toString(), null))
                                return@use
                            }
                            val choices = json.optJSONArray("choices") ?: continue
                            if (choices.length() == 0) continue
                            val choice = choices.getJSONObject(0)
                            if (choice.optString("finish_reason") == "error") {
                                callback.onError(
                                    OpenRouterException(
                                        httpCode = null,
                                        upstreamCode = "provider_error",
                                        message = "The provider stopped the response with an error.",
                                    ),
                                )
                                return@use
                            }
                            val delta = choice.optJSONObject("delta") ?: continue
                            val content = delta.optString("content")
                            if (content.isNotEmpty()) callback.onToken(content)
                        }
                    } catch (e: Exception) {
                        callback.onError(
                            if (e is OpenRouterException) e
                            else OpenRouterException(
                                httpCode = null,
                                upstreamCode = "stream_interrupted",
                                message = e.message ?: "The response stream was interrupted.",
                            ),
                        )
                        return@use
                    }
                    callback.onComplete()
                }
            }
        })
        return call
    }

    suspend fun fetchModels(apiKey: String): List<OpenRouterModel> {
        val request = Request.Builder()
            .url(BASE_URL + "/models")
            .header("Authorization", "Bearer $apiKey")
            .build()
        val models = suspendCancellableCoroutine<List<OpenRouterModel>> { cont ->
            val call = client.newCall(request)
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    cont.resumeWithException(
                        OpenRouterException(
                            httpCode = null,
                            upstreamCode = null,
                            message = e.message ?: "Could not reach OpenRouter.",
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
                            val json = JSONObject(bodyText)
                            val data = json.optJSONArray("data") ?: JSONArray()
                            val result = mutableListOf<OpenRouterModel>()
                            for (i in 0 until data.length()) {
                                val m = data.getJSONObject(i)
                                val id = m.optString("id")
                                if (id.isBlank() || id.endsWith(":batch")) continue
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
                                val provider = m.optString("provider").ifBlank {
                                    name.substringBefore(": ")
                                        .takeIf { it != name }
                                        ?.trim()
                                        ?: id.substringBefore("/").ifBlank { "openrouter" }
                                }
                                val promptPrice = m.optJSONObject("pricing")
                                    ?.optString("prompt")
                                    ?.toDoubleOrNull()
                                result.add(
                                    OpenRouterModel(
                                        id = id,
                                        name = name,
                                        provider = provider,
                                        contextLength = if (m.has("context_length")) m.optInt("context_length") else null,
                                        isFree = promptPrice == 0.0,
                                        supportsImages = acceptsImages,
                                    ),
                                )
                            }
                            cont.resume(result)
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
}
