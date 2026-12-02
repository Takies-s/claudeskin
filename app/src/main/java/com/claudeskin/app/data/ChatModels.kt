package com.claudeskin.app.data

data class OpenRouterModel(
    val id: String,
    val name: String,
    val provider: String,
    val contextLength: Int? = null,
    val isFree: Boolean = false,
)

data class ChatMessage(
    val id: String,
    val role: String, // "user" | "assistant"
    val content: String,
    val modelId: String? = null,
    val isError: Boolean = false,
    /** Short machine-readable label, e.g. "HTTP 404 · model_not_found". */
    val errorCode: String? = null,
    /** Human-readable upstream message. */
    val errorDetail: String? = null,
)

data class Conversation(
    val id: String,
    val title: String,
    val messages: List<ChatMessage>,
    val updatedAt: Long,
)
