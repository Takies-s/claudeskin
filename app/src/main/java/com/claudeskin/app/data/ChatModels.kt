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
)

data class Conversation(
    val id: String,
    val title: String,
    val messages: List<ChatMessage>,
    val updatedAt: Long,
)
