package com.claudeskin.app.data

/** Older name for [ProviderModel], kept so saved code and UI read naturally. */
typealias OpenRouterModel = ProviderModel

/** An image copied into app-private storage; [path] is relative to filesDir. */
data class Attachment(
    val id: String,
    val path: String,
    val mime: String,
    val name: String? = null,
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
    val attachments: List<Attachment> = emptyList(),
    /** True when the user stopped the response before the model finished. */
    val stopped: Boolean = false,
)

data class Conversation(
    val id: String,
    val title: String,
    val messages: List<ChatMessage>,
    val updatedAt: Long,
    val projectId: String? = null,
)

data class Project(
    val id: String,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    /** Pinned projects sit above the rest in the Projects tab. */
    val pinned: Boolean = false,
)
