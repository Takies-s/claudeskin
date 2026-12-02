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

    fun streamChat(
        apiKey: String,
        model: String,
        messages: List<Map<String, String>>,
        callback: StreamCallback,
    ): Call {
        val body = JSONObject().apply {
            put("model", model)
            put("stream", true)
            put("messages", JSONArray().apply {
                messages.forEach { m ->
                    put(JSONObject().apply {
                        put("role", m["role"] ?: "user")
                        put("content", m["content"] ?: "")
                    })
                }
            })
        }
        val bodyString = body.toString()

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
                callback.onError(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { r ->
                    if (r.code != 200) {
                        val bodyText = r.body?.string() ?: ""
                        val errorMessage = try {
                            JSONObject(bodyText).optJSONObject("error")?.optString("message")
                                ?.takeIf { it.isNotBlank() }
                                ?: "HTTP ${r.code}"
                        } catch (_: Exception) {
                            "HTTP ${r.code}"
                        }
                        callback.onError(IOException(errorMessage))
                        return@use
                    }
                    val source = r.body?.source()
                    if (source == null) {
                        callback.onError(IOException("Empty response"))
                        return@use
                    }
                    try {
                        while (!source.exhausted()) {
                            val line = source.readUtf8Line() ?: break
                            val trimmed = line.trim()
                            if (trimmed.isEmpty() || !trimmed.startsWith("data:")) continue
                            val data = trimmed.removePrefix("data:").trim()
                            if (data == "[DONE]") break
                            try {
                                val json = JSONObject(data)
                                val streamError = json.optJSONObject("error")
                                    ?.optString("message")
                                    ?.takeIf { it.isNotBlank() }
                                if (streamError != null) {
                                    callback.onError(IOException(streamError))
                                    return@use
                                }
                                val choices = json.optJSONArray("choices") ?: continue
                                if (choices.length() > 0) {
                                    val delta = choices.getJSONObject(0).optJSONObject("delta") ?: continue
                                    val content = delta.optString("content")
                                    if (content.isNotEmpty()) callback.onToken(content)
                                }
                            } catch (_: Exception) {
                                // ignore malformed keep-alive / partial chunks
                            }
                        }
                    } catch (e: Exception) {
                        callback.onError(e)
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
                    cont.cancel(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { r ->
                        val bodyText = r.body?.string() ?: "{}"
                        if (r.code != 200) {
                            cont.resumeWithException(IOException("Failed to load models: HTTP ${r.code}"))
                        } else {
                            try {
                                val json = JSONObject(bodyText)
                                val data = json.optJSONArray("data") ?: JSONArray()
                                val result = mutableListOf<OpenRouterModel>()
                                for (i in 0 until data.length()) {
                                    val m = data.getJSONObject(i)
                                    val id = m.optString("id")
                                    if (id.endsWith(":batch")) continue
                                    val outputModalities = m.optJSONObject("architecture")?.optJSONArray("output_modalities")
                                    val producesText = outputModalities == null ||
                                        (0 until outputModalities.length()).any {
                                            outputModalities.optString(it).equals("text", ignoreCase = true)
                                        }
                                    if (!producesText) continue
                                    val name = m.optString("name")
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
                                        ),
                                    )
                                }
                                cont.resume(result)
                            } catch (e: Exception) {
                                cont.resumeWithException(e)
                            }
                        }
                    }
                }
            })
            cont.invokeOnCancellation { call.cancel() }
        }
        return models
    }
}
