package com.claudeskin.app.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.claudeskin.app.data.ChatMessage
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.OpenRouter
import com.claudeskin.app.data.OpenRouterException
import com.claudeskin.app.data.OpenRouterModel
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ClaudeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences =
        application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val chatsFile = File(application.filesDir, "conversations.json")

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _activeId = MutableStateFlow<String?>(null)
    val activeId: StateFlow<String?> = _activeId.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _generating = MutableStateFlow(false)
    val generating: StateFlow<Boolean> = _generating.asStateFlow()

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _models = MutableStateFlow<List<OpenRouterModel>>(emptyList())
    val models: StateFlow<List<OpenRouterModel>> = _models.asStateFlow()

    private val _selectedModelId = MutableStateFlow(OpenRouter.DEFAULT_MODEL)
    val selectedModelId: StateFlow<String> = _selectedModelId.asStateFlow()

    private val _apiKey = MutableStateFlow("")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var activeCall: okhttp3.Call? = null
    private var generationId: String? = null
    private var catalogLoading = false

    init {
        _apiKey.value = prefs.getString(PREF_API_KEY, "") ?: ""
        _selectedModelId.value = prefs.getString(PREF_MODEL, OpenRouter.DEFAULT_MODEL) ?: OpenRouter.DEFAULT_MODEL
        loadChats()
        refreshModels()
    }

    // ---------- persistence ----------

    private fun loadChats() {
        try {
            if (chatsFile.exists()) {
                val json = chatsFile.readText()
                val type = object : TypeToken<List<Conversation>>() {}.type
                val list: List<Conversation> = gson.fromJson(json, type) ?: emptyList()
                _conversations.value = list
            }
        } catch (_: Exception) {
            // start fresh on corrupt file
        }
        val active = _activeId.value
        val convo = _conversations.value.firstOrNull { it.id == active } ?: _conversations.value.lastOrNull()
        if (convo != null) {
            _activeId.value = convo.id
            _messages.value = convo.messages
        }
    }

    private fun saveChats() {
        try {
            chatsFile.writeText(gson.toJson(_conversations.value))
        } catch (_: Exception) {
        }
    }

    // ---------- conversations ----------

    fun newChat() {
        if (generating.value) stopGenerating()
        _activeId.value = null
        _messages.value = emptyList()
        _input.value = ""
    }

    fun selectChat(convoId: String) {
        if (generating.value) stopGenerating()
        _activeId.value = convoId
        _messages.value = _conversations.value.firstOrNull { it.id == convoId }?.messages ?: emptyList()
    }

    fun clearConversation() {
        val convoId = _activeId.value ?: return
        _conversations.update { list ->
            list.map { if (it.id == convoId) it.copy(messages = emptyList(), updatedAt = System.currentTimeMillis()) else it }
        }
        _messages.value = emptyList()
        saveChats()
    }

    // ---------- settings ----------

    fun setApiKey(key: String) {
        _apiKey.value = key
        prefs.edit().putString(PREF_API_KEY, key).apply()
    }

    fun setSelectedModel(modelId: String) {
        _selectedModelId.value = modelId
        prefs.edit().putString(PREF_MODEL, modelId).apply()
    }

    // ---------- input ----------

    fun updateInput(text: String) {
        _input.value = text
    }

    fun clearInput() {
        _input.value = ""
    }

    // ---------- model catalog ----------

    fun refreshModels() {
        val key = _apiKey.value
        if (key.isBlank() || catalogLoading) {
            if (key.isBlank()) _models.value = emptyList()
            return
        }
        catalogLoading = true
        viewModelScope.launch {
            try {
                val fetched = OpenRouter.fetchModels(key)
                val sorted = sortModels(fetched)
                _models.value = sorted
                if (sorted.isNotEmpty() && sorted.none { it.id == _selectedModelId.value }) {
                    val preferred = sorted.firstOrNull { it.id.startsWith("anthropic/") } ?: sorted.first()
                    setSelectedModel(preferred.id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val detail = if (e is OpenRouterException) {
                    "${e.displayCode()} — ${e.displayDetail()}"
                } else {
                    e.message ?: "Check your API key and connection."
                }
                _error.value = "Couldn't load the model catalog. $detail"
            } finally {
                catalogLoading = false
            }
        }
    }

    private fun sortModels(models: List<OpenRouterModel>): List<OpenRouterModel> {
        fun isClaude(m: OpenRouterModel) = m.provider.contains("Anthropic", ignoreCase = true) ||
            m.id.contains("anthropic/", ignoreCase = true) ||
            m.id.contains("claude", ignoreCase = true)
        return models.sortedWith(
            compareBy(
                { if (isClaude(it)) 0 else 1 },
                { it.provider.lowercase() },
                { it.id.lowercase() },
            ),
        )
    }

    // ---------- chat ----------

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _generating.value) return
        if (_apiKey.value.isBlank()) {
            _error.value = "Add your OpenRouter API key in Settings first."
            return
        }

        val existing = _activeId.value?.takeIf { id -> _conversations.value.any { it.id == id } }
        if (existing == null) {
            val convo = Conversation(
                id = UUID.randomUUID().toString(),
                title = trimmed.take(60),
                messages = emptyList(),
                updatedAt = System.currentTimeMillis(),
            )
            _conversations.update { it + convo }
            _activeId.value = convo.id
        }
        val modelId = _selectedModelId.value

        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), role = "user", content = trimmed, modelId = modelId)
        val assistantMsg = ChatMessage(id = UUID.randomUUID().toString(), role = "assistant", content = "", modelId = modelId)

        val newMessages = _messages.value + userMsg + assistantMsg
        commitMessages(newMessages)
        _input.value = ""

        val history = historyOf(newMessages)
        startGeneration(history, modelId, assistantMsg)
    }

    /** Re-sends the user turn that produced [errorMessageId], replacing the failed reply. */
    fun retry(errorMessageId: String) {
        if (_generating.value) return
        val list = _messages.value
        val index = list.indexOfFirst { it.id == errorMessageId }
        if (index <= 0) return
        val base = list.take(index)
        if (base.none { it.role == "user" }) return
        if (_apiKey.value.isBlank()) {
            _error.value = "Add your OpenRouter API key in Settings first."
            return
        }

        val modelId = _selectedModelId.value
        val assistantMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "assistant",
            content = "",
            modelId = modelId,
        )
        commitMessages(base + assistantMsg)
        startGeneration(historyOf(base), modelId, assistantMsg)
    }

    private fun historyOf(messages: List<ChatMessage>): List<Map<String, String>> =
        messages
            .filter { !it.isError && it.content.isNotBlank() }
            .map { mapOf("role" to it.role, "content" to it.content) }

    private fun startGeneration(
        history: List<Map<String, String>>,
        modelId: String,
        assistantMsg: ChatMessage,
    ) {
        _generating.value = true
        generationId = assistantMsg.id
        activeCall = OpenRouter.streamChat(
            _apiKey.value,
            modelId,
            history,
            object : OpenRouter.StreamCallback {
                override fun onToken(token: String) {
                    if (generationId != assistantMsg.id) return
                    _messages.update { list ->
                        list.map { if (it.id == assistantMsg.id) it.copy(content = it.content + token) else it }
                    }
                    syncActiveConversation()
                }

                override fun onComplete() {
                    if (generationId != assistantMsg.id) return
                    finishGeneration(assistantMsg.id)
                    val msg = _messages.value.firstOrNull { it.id == assistantMsg.id }
                    if (msg != null && !msg.isError && msg.content.isBlank()) {
                        markFailed(
                            assistantMsg.id,
                            "HTTP 200 · empty_response",
                            "The model returned an empty response. It may be unavailable right now — try another model or retry.",
                        )
                    } else {
                        syncActiveConversation()
                        saveChats()
                    }
                }

                override fun onError(error: Exception) {
                    if (generationId != assistantMsg.id) return
                    finishGeneration(assistantMsg.id)
                    val api = error as? OpenRouterException
                    val code = api?.displayCode() ?: "NETWORK"
                    val detail = api?.displayDetail()
                        ?: error.message
                        ?: "Check your connection and API key, then try again."
                    markFailed(assistantMsg.id, code, detail)
                    _error.value = "$code — $detail"
                }
            },
        )
    }

    private fun finishGeneration(id: String) {
        if (generationId == id) {
            generationId = null
            activeCall = null
            _generating.value = false
        }
    }

    private fun markFailed(id: String, code: String, detail: String) {
        _messages.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(isError = true, errorCode = code, errorDetail = detail)
                } else {
                    it
                }
            }
        }
        syncActiveConversation()
        saveChats()
    }

    fun clearError() {
        _error.value = null
    }

    fun stopGenerating() {
        val id = generationId
        generationId = null
        activeCall?.cancel()
        activeCall = null
        _generating.value = false
        if (id != null) {
            val msg = _messages.value.firstOrNull { it.id == id }
            if (msg != null && msg.content.isBlank()) {
                _messages.update { list -> list.filterNot { it.id == id } }
            }
        }
        syncActiveConversation()
        saveChats()
    }

    private fun commitMessages(newList: List<ChatMessage>) {
        _messages.value = newList
        val convoId = _activeId.value
        val firstUser = newList.firstOrNull { it.role == "user" }?.content?.trim().orEmpty()
        if (convoId != null) {
            _conversations.update { list ->
                list.map { convo ->
                    if (convo.id == convoId) {
                        val newTitle = when {
                            convo.title.isBlank() || convo.title == "New chat" -> firstUser.take(60)
                            else -> convo.title
                        }
                        convo.copy(
                            title = newTitle.ifBlank { "New chat" },
                            messages = newList,
                            updatedAt = System.currentTimeMillis(),
                        )
                    } else {
                        convo
                    }
                }
            }
        }
        saveChats()
    }

    private fun syncActiveConversation() {
        val list = _messages.value
        val convoId = _activeId.value ?: return
        _conversations.update { all ->
            all.map { convo ->
                if (convo.id == convoId) convo.copy(messages = list, updatedAt = System.currentTimeMillis()) else convo
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeCall?.cancel()
        activeCall = null
        generationId = null
    }

    companion object {
        const val PREFS_NAME = "claudeskin_prefs"
        const val PREF_API_KEY = "openrouter_api_key"
        const val PREF_MODEL = "openrouter_model"
    }
}
