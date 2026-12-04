package com.claudeskin.app.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.claudeskin.app.data.Attachment
import com.claudeskin.app.data.ChatMessage
import com.claudeskin.app.data.CodeSession
import com.claudeskin.app.data.ConnectorEntry
import com.claudeskin.app.data.ConnectorId
import com.claudeskin.app.data.ConnectorRepo
import com.claudeskin.app.data.Connectors
import com.claudeskin.app.data.sessionSystemPrompt
import com.claudeskin.app.data.ChatTurn
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.MediaStore
import com.claudeskin.app.data.Mcp
import com.claudeskin.app.data.McpTool
import com.claudeskin.app.data.OpenRouter
import com.claudeskin.app.data.OpenRouterException
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.data.Project
import com.claudeskin.app.data.Provider
import com.claudeskin.app.data.Skill
import com.claudeskin.app.data.SkillStore
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ClaudeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences =
        application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val chatsFile = File(application.filesDir, "conversations.json")
    private val projectsFile = File(application.filesDir, "projects.json")
    private val sessionsFile = File(application.filesDir, "code_sessions.json")
    private val skillsFile = File(application.filesDir, "skills.json")

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _projects = MutableStateFlow<List<Project>>(emptyList())
    val projects: StateFlow<List<Project>> = _projects.asStateFlow()

    private val _sessions = MutableStateFlow<List<CodeSession>>(emptyList())
    val sessions: StateFlow<List<CodeSession>> = _sessions.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _activeId = MutableStateFlow<String?>(null)
    val activeId: StateFlow<String?> = _activeId.asStateFlow()

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _generating = MutableStateFlow(false)
    val generating: StateFlow<Boolean> = _generating.asStateFlow()

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<Attachment>>(emptyList())
    val pendingAttachments: StateFlow<List<Attachment>> = _pendingAttachments.asStateFlow()

    private val _models = MutableStateFlow<List<OpenRouterModel>>(emptyList())
    val models: StateFlow<List<OpenRouterModel>> = _models.asStateFlow()

    private val _selectedModelId = MutableStateFlow(OpenRouter.DEFAULT_MODEL)
    val selectedModelId: StateFlow<String> = _selectedModelId.asStateFlow()

    private val _effort = MutableStateFlow(Effort.Medium)
    val effort: StateFlow<Effort> = _effort.asStateFlow()

    private val _apiKey = MutableStateFlow("")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _userName = MutableStateFlow("")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _provider = MutableStateFlow(Provider.OpenRouter)
    val provider: StateFlow<Provider> = _provider.asStateFlow()

    private val _baseUrl = MutableStateFlow("")
    val baseUrl: StateFlow<String> = _baseUrl.asStateFlow()

    private val _responseSerif = MutableStateFlow(true)
    val responseSerif: StateFlow<Boolean> = _responseSerif.asStateFlow()

    /** Standing system prompt, sent with every generation. */
    private val _systemPrompt = MutableStateFlow(DEFAULT_SYSTEM_PROMPT)
    val systemPrompt: StateFlow<String> = _systemPrompt.asStateFlow()

    /** Connector id -> the account it's connected as. */
    private val _connectors = MutableStateFlow<Map<ConnectorId, String>>(emptyMap())
    val connectors: StateFlow<Map<ConnectorId, String>> = _connectors.asStateFlow()

    /** Skills the user created; enabled ones are appended to the system prompt. */
    private val _skills = MutableStateFlow<List<Skill>>(emptyList())
    val skills: StateFlow<List<Skill>> = _skills.asStateFlow()

    /** Last MCP browse session id, reused for the next tool call. */
    private var mcpSessionId: String? = null

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var activeCall: okhttp3.Call? = null
    private var generationId: String? = null
    private var catalogLoading = false
    private var catalogStale = true

    /** The conversations list is mirrored at most this often while streaming. */
    private var lastConversationSyncAt = 0L

    /** Unsent text survives switching chats during this session. */
    private val drafts = mutableMapOf<String, String>()

    init {
        _responseSerif.value = prefs.getBoolean(PREF_RESPONSE_SERIF, true)
_userName.value = prefs.getString(PREF_USER_NAME, "") ?: ""
        _systemPrompt.value = prefs.getString(PREF_SYSTEM_PROMPT, null) ?: DEFAULT_SYSTEM_PROMPT
        val savedProvider = Provider.fromId(prefs.getString(PREF_PROVIDER, null))
        _provider.value = savedProvider
        _apiKey.value = savedKey(savedProvider)
        _baseUrl.value = prefs.getString(basePref(savedProvider), "") ?: ""
        _selectedModelId.value = savedModel(savedProvider)
        _effort.value = runCatching {
            Effort.valueOf(prefs.getString(PREF_EFFORT, Effort.Medium.name) ?: Effort.Medium.name)
        }.getOrDefault(Effort.Medium)
        loadProjects()
        loadSessions()
        loadChats()
        loadConnectors()
        loadSkills()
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
        val convo = _conversations.value.maxByOrNull { it.updatedAt }
        if (convo != null) {
            _activeId.value = convo.id
            _activeProjectId.value = convo.projectId
            _messages.value = convo.messages
            _activeSessionId.value =
                _sessions.value.firstOrNull { it.conversationId == convo.id }?.id
        }
    }

    private fun loadProjects() {
        try {
            if (projectsFile.exists()) {
                val type = object : TypeToken<List<Project>>() {}.type
                _projects.value = gson.fromJson(projectsFile.readText(), type) ?: emptyList()
            }
        } catch (_: Exception) {
            _projects.value = emptyList()
        }
    }

    private fun loadSessions() {
        try {
            if (sessionsFile.exists()) {
                val type = object : TypeToken<List<CodeSession>>() {}.type
                _sessions.value = gson.fromJson(sessionsFile.readText(), type) ?: emptyList()
            }
        } catch (_: Exception) {
            _sessions.value = emptyList()
        }
    }

    private fun saveSessions() {
        try {
            sessionsFile.writeText(gson.toJson(_sessions.value))
        } catch (_: Exception) {
        }
    }

    private fun loadSkills() {
        _skills.value = SkillStore.load(skillsFile)
    }

    private fun loadConnectors() {
        val githubLogin = prefs.getString(PREF_CONNECTOR_GITHUB_LOGIN, null)
        if (!githubLogin.isNullOrBlank()) {
            _connectors.value = _connectors.value + (ConnectorId.GitHub to githubLogin)
        }
        val driveUser = prefs.getString(PREF_CONNECTOR_DRIVE_USER, null)
        if (!driveUser.isNullOrBlank()) {
            _connectors.value = _connectors.value + (ConnectorId.GoogleDrive to driveUser)
        }
        val mcpName = prefs.getString(PREF_CONNECTOR_MCP_NAME, null)
        if (!mcpName.isNullOrBlank()) {
            _connectors.value = _connectors.value + (ConnectorId.Mcp to mcpName)
        }
    }

    // ---------- connectors ----------

    /** Verifies a PAT against GitHub and stores it; throws [ConnectorException]. */
    suspend fun connectGitHub(pat: String): String {
        val login = Connectors.githubLogin(pat.trim())
        prefs.edit()
            .putString(PREF_CONNECTOR_GITHUB, pat.trim())
            .putString(PREF_CONNECTOR_GITHUB_LOGIN, login)
            .apply()
        _connectors.value = _connectors.value + (ConnectorId.GitHub to login)
        return login
    }

    /** Verifies a Drive OAuth access token and stores it; throws [ConnectorException]. */
    suspend fun connectGoogleDrive(token: String): String {
        val user = Connectors.driveUser(token.trim())
        prefs.edit()
            .putString(PREF_CONNECTOR_DRIVE, token.trim())
            .putString(PREF_CONNECTOR_DRIVE_USER, user)
            .apply()
        _connectors.value = _connectors.value + (ConnectorId.GoogleDrive to user)
        return user
    }

    /** Handshakes with an MCP server, stores the endpoint, and returns its name. */
    suspend fun connectMcp(url: String, token: String, name: String): String {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            throw com.claudeskin.app.data.ConnectorException("The MCP server URL must start with http:// or https://.")
        }
        val (session, tools) = Mcp.listTools(cleanUrl, token.trim())
        mcpSessionId = session.id
        val serverName = name.trim().ifBlank { session.serverName }
        prefs.edit()
            .putString(PREF_CONNECTOR_MCP_URL, cleanUrl)
            .putString(PREF_CONNECTOR_MCP_TOKEN, token.trim())
            .putString(PREF_CONNECTOR_MCP_NAME, serverName)
            .apply()
        _connectors.value = _connectors.value + (ConnectorId.Mcp to "$serverName · ${tools.size} tools")
        return serverName
    }

    fun disconnectConnector(id: ConnectorId) {
        val (tokenKey, userKey) = when (id) {
            ConnectorId.GitHub -> PREF_CONNECTOR_GITHUB to PREF_CONNECTOR_GITHUB_LOGIN
            ConnectorId.GoogleDrive -> PREF_CONNECTOR_DRIVE to PREF_CONNECTOR_DRIVE_USER
            ConnectorId.Mcp -> PREF_CONNECTOR_MCP_TOKEN to PREF_CONNECTOR_MCP_NAME
        }
        prefs.edit().remove(tokenKey).remove(userKey).apply()
        if (id == ConnectorId.Mcp) {
            prefs.edit().remove(PREF_CONNECTOR_MCP_URL).apply()
            mcpSessionId = null
        }
        _connectors.value = _connectors.value - id
    }

    private fun connectorCredential(id: ConnectorId): String {
        val key = when (id) {
            ConnectorId.GitHub -> PREF_CONNECTOR_GITHUB
            ConnectorId.GoogleDrive -> PREF_CONNECTOR_DRIVE
            ConnectorId.Mcp -> PREF_CONNECTOR_MCP_TOKEN
        }
        return prefs.getString(key, null).orEmpty().ifBlank {
            throw com.claudeskin.app.data.ConnectorException("${id.label} isn't connected.")
        }
    }

    /** Fresh MCP browse: re-initializes and returns (session id, tools). */
    suspend fun mcpTools(): Pair<String?, List<McpTool>> {
        val url = prefs.getString(PREF_CONNECTOR_MCP_URL, null).orEmpty().ifBlank {
            throw com.claudeskin.app.data.ConnectorException("Custom MCP isn't connected.")
        }
        val (session, tools) = Mcp.listTools(url, connectorCredential(ConnectorId.Mcp))
        mcpSessionId = session.id
        return session.id to tools
    }

    suspend fun mcpCall(sessionId: String?, tool: McpTool, argumentsJson: String): String {
        val url = prefs.getString(PREF_CONNECTOR_MCP_URL, null).orEmpty().ifBlank {
            throw com.claudeskin.app.data.ConnectorException("Custom MCP isn't connected.")
        }
        val arguments = try {
            org.json.JSONObject(argumentsJson.trim().ifBlank { "{}" })
        } catch (_: Exception) {
            throw com.claudeskin.app.data.ConnectorException("That isn't valid JSON for ${tool.name}.")
        }
        val result = Mcp.callTool(
            url = url,
            bearer = connectorCredential(ConnectorId.Mcp),
            sessionId = sessionId ?: mcpSessionId,
            tool = tool,
            arguments = arguments,
        )
        mcpSessionId = sessionId ?: mcpSessionId
        return result
    }

    suspend fun githubRepos(): List<ConnectorRepo> =
        Connectors.githubRepos(connectorCredential(ConnectorId.GitHub))

    suspend fun githubTree(repo: String, branch: String): List<String> =
        Connectors.githubTree(connectorCredential(ConnectorId.GitHub), repo, branch)

    suspend fun githubFile(repo: String, path: String, branch: String): String? =
        Connectors.githubFile(connectorCredential(ConnectorId.GitHub), repo, path, branch)

    suspend fun driveFiles(): List<ConnectorEntry> =
        Connectors.driveFiles(connectorCredential(ConnectorId.GoogleDrive))

    suspend fun driveFile(entry: ConnectorEntry): String =
        Connectors.driveFile(connectorCredential(ConnectorId.GoogleDrive), entry)

    // ---------- skills ----------

    fun addSkill(name: String, instructions: String): Skill? {
        val cleanName = name.trim()
        val cleanBody = instructions.trim()
        if (cleanName.isBlank() || cleanBody.isBlank()) return null
        val skill = Skill(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            instructions = cleanBody,
        )
        _skills.value = _skills.value + skill
        SkillStore.save(skillsFile, _skills.value)
        return skill
    }

    fun renameSkill(id: String, name: String, instructions: String) {
        _skills.value = _skills.value.map { skill ->
            if (skill.id == id) {
                skill.copy(
                    name = name.trim().ifBlank { skill.name },
                    instructions = instructions.trim().ifBlank { skill.instructions },
                    updatedAt = System.currentTimeMillis(),
                )
            } else {
                skill
            }
        }
        SkillStore.save(skillsFile, _skills.value)
    }

    fun deleteSkill(id: String) {
        _skills.value = _skills.value.filterNot { it.id == id }
        SkillStore.save(skillsFile, _skills.value)
    }

    fun toggleSkill(id: String) {
        _skills.value = _skills.value.map { skill ->
            if (skill.id == id) {
                skill.copy(enabled = !skill.enabled, updatedAt = System.currentTimeMillis())
            } else {
                skill
            }
        }
        SkillStore.save(skillsFile, _skills.value)
    }

    // ---------- code sessions ----------

    fun createSession(title: String, repo: String, branch: String, instructions: String): CodeSession? {
        val name = title.trim()
        if (name.isBlank()) return null
        val session = CodeSession(
            id = UUID.randomUUID().toString(),
            title = name,
            repo = repo.trim(),
            branch = branch.trim().ifBlank { "main" },
            instructions = instructions.trim().ifBlank { null },
        )
        _sessions.update { listOf(session) + it }
        saveSessions()
        return session
    }

    fun renameSession(id: String, title: String) {
        val name = title.trim()
        if (name.isBlank()) return
        _sessions.update { list ->
            list.map {
                if (it.id == id) it.copy(title = name, updatedAt = System.currentTimeMillis()) else it
            }
        }
        saveSessions()
    }

    fun deleteSession(id: String) {
        _sessions.update { list -> list.filterNot { it.id == id } }
        if (_activeSessionId.value == id) _activeSessionId.value = null
        saveSessions()
    }

    fun editInstructions(id: String, text: String) {
        _sessions.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(instructions = text.trim().ifBlank { null }, updatedAt = System.currentTimeMillis())
                } else {
                    it
                }
            }
        }
        saveSessions()
    }

    /** Opens the session's chat, creating one linked to the session when needed. */
    fun openSession(id: String) {
        val session = _sessions.value.firstOrNull { it.id == id } ?: return
        val convo = session.conversationId
            ?.let { cid -> _conversations.value.firstOrNull { it.id == cid } }
        if (convo != null) {
            selectChat(convo.id)
        } else {
            newChat()
        }
        _activeSessionId.value = id
    }

    fun leaveSession() {
        _activeSessionId.value = null
    }

    private fun linkSessionToConversation(conversationId: String) {
        val sessionId = _activeSessionId.value ?: return
        _sessions.update { list ->
            list.map {
                if (it.id == sessionId) {
                    it.copy(conversationId = conversationId, updatedAt = System.currentTimeMillis())
                } else {
                    it
                }
            }
        }
        saveSessions()
    }

    private fun saveChats() {
        try {
            chatsFile.writeText(gson.toJson(_conversations.value))
        } catch (_: Exception) {
        }
    }

    private fun saveProjects() {
        try {
            projectsFile.writeText(gson.toJson(_projects.value))
        } catch (_: Exception) {
        }
    }

    // ---------- conversations ----------

    fun newChat(projectId: String? = _activeProjectId.value) {
        stashDraft()
        if (generating.value) stopGenerating()
        _activeId.value = null
        _activeProjectId.value = projectId
        _activeSessionId.value = null
        _messages.value = emptyList()
        _input.value = drafts[draftKey()] ?: ""
    }

    fun selectChat(convoId: String) {
        stashDraft()
        if (generating.value) stopGenerating()
        val convo = _conversations.value.firstOrNull { it.id == convoId } ?: return
        _activeId.value = convoId
        _activeProjectId.value = convo.projectId
        _activeSessionId.value = _sessions.value.firstOrNull { it.conversationId == convoId }?.id
        _messages.value = convo.messages
        _input.value = drafts[draftKey()] ?: ""
    }

    fun clearConversation() {
        val convoId = _activeId.value ?: return
        _messages.value = emptyList()
        _conversations.update { list ->
            list.map {
                if (it.id == convoId) {
                    it.copy(messages = emptyList(), updatedAt = System.currentTimeMillis())
                } else {
                    it
                }
            }
        }
        saveChats()
    }

    fun renameConversation(convoId: String, title: String) {
        val clean = title.trim().take(120)
        if (clean.isEmpty()) return
        _conversations.update { list ->
            list.map { if (it.id == convoId) it.copy(title = clean) else it }
        }
        saveChats()
    }

    fun deleteConversation(convoId: String) {
        _conversations.update { list -> list.filterNot { it.id == convoId } }
        val removed = _conversations.value
        if (_activeId.value == convoId) {
            val next = removed.maxByOrNull { it.updatedAt }
            _activeId.value = next?.id
            _messages.value = next?.messages ?: emptyList()
            _input.value = ""
            _activeProjectId.value = next?.projectId
        }
        saveChats()
    }

    // ---------- projects ----------

    fun createProject(name: String): String? {
        val clean = name.trim().take(80)
        if (clean.isEmpty()) return null
        val project = Project(id = UUID.randomUUID().toString(), name = clean)
        _projects.update { it + project }
        saveProjects()
        return project.id
    }

    fun toggleProjectPin(projectId: String) {
        _projects.update { list ->
            list.map { if (it.id == projectId) it.copy(pinned = !it.pinned) else it }
        }
        saveProjects()
    }

    fun renameProject(projectId: String, name: String) {
        val clean = name.trim().take(80)
        if (clean.isEmpty()) return
        _projects.update { list ->
            list.map { if (it.id == projectId) it.copy(name = clean, updatedAt = System.currentTimeMillis()) else it }
        }
        saveProjects()
    }

    fun deleteProject(projectId: String) {
        _projects.update { list -> list.filterNot { it.id == projectId } }
        _conversations.update { list ->
            list.map { if (it.projectId == projectId) it.copy(projectId = null) else it }
        }
        if (_activeProjectId.value == projectId) _activeProjectId.value = null
        saveProjects()
        saveChats()
    }

    fun setActiveProject(projectId: String?) {
        _activeProjectId.value = projectId
    }

    // ---------- settings ----------

    fun setApiKey(key: String) {
        val clean = key.trim()
        if (clean == _apiKey.value) return
        _apiKey.value = clean
        prefs.edit().putString(keyPref(_provider.value), clean).apply()
        catalogStale = true
        _models.value = emptyList()
        if (clean.isNotBlank() || !_provider.value.requiresKey) refreshModels()
    }

    fun setBaseUrl(url: String) {
        val clean = url.trim()
        if (clean == _baseUrl.value) return
        _baseUrl.value = clean
        prefs.edit().putString(basePref(_provider.value), clean).apply()
        catalogStale = true
        _models.value = emptyList()
        refreshModels()
    }

    /**
     * Switches provider, remembering a key, base URL and model per provider so
     * moving between OpenRouter and a local server doesn't wipe either.
     */
    fun setResponseFont(serif: Boolean) {
        _responseSerif.value = serif
        prefs.edit().putBoolean(PREF_RESPONSE_SERIF, serif).apply()
    }

    /** Shown in the empty state greeting ("Welcome, <name>"), as in the real app. */
    fun setUserName(name: String) {
        val trimmed = name.trim()
        _userName.value = trimmed
        prefs.edit().putString(PREF_USER_NAME, trimmed).apply()
    }

    fun setProvider(provider: Provider) {
        if (provider == _provider.value) return
        stopGenerating()
        _provider.value = provider
        prefs.edit().putString(PREF_PROVIDER, provider.id).apply()
        _apiKey.value = savedKey(provider)
        _baseUrl.value = prefs.getString(basePref(provider), "") ?: ""
        _selectedModelId.value = savedModel(provider)
        _models.value = emptyList()
        catalogStale = true
        _error.value = null
        refreshModels()
    }

    fun setSystemPrompt(text: String) {
        val clean = text.trim()
        if (clean == _systemPrompt.value) return
        _systemPrompt.value = clean
        prefs.edit().putString(PREF_SYSTEM_PROMPT, clean).apply()
    }

    fun resetSystemPrompt() {
        _systemPrompt.value = DEFAULT_SYSTEM_PROMPT
        prefs.edit().putString(PREF_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT).apply()
    }

    fun setEffort(effort: Effort) {
        _effort.value = effort
        prefs.edit().putString(PREF_EFFORT, effort.name).apply()
    }

    /** Models the user has told us not to nag about Max thinking again. */
    private val _maxNudgeDismissed = MutableStateFlow<Set<String>>(emptySet())
    val maxNudgeDismissed: StateFlow<Set<String>> = _maxNudgeDismissed.asStateFlow()

    fun dismissMaxNudge(modelId: String) {
        _maxNudgeDismissed.update { it + modelId }
    }

    /** Switch the current model to the deepest thinking level. */
    fun useMaxEffort() {
        setEffort(Effort.Max)
    }

    fun setSelectedModel(modelId: String) {
        _selectedModelId.value = modelId
        prefs.edit().putString(modelPref(_provider.value), modelId).apply()
    }

    private fun savedKey(provider: Provider): String {
        val stored = prefs.getString(keyPref(provider), null)
        if (stored != null) return stored
        return if (provider.isOpenRouter) prefs.getString(PREF_API_KEY, "") ?: "" else ""
    }

    private fun savedModel(provider: Provider): String {
        val stored = prefs.getString(modelPref(provider), null)
        if (!stored.isNullOrBlank()) return stored
        if (provider.isOpenRouter) {
            prefs.getString(PREF_MODEL, null)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return provider.defaultModel.ifBlank { OpenRouter.DEFAULT_MODEL }
    }

    private fun keyPref(provider: Provider): String = "api_key_${provider.id}"
    private fun modelPref(provider: Provider): String = "model_${provider.id}"
    private fun basePref(provider: Provider): String = "base_url_${provider.id}"

    // ---------- input & attachments ----------

    fun updateInput(text: String) {
        _input.value = text
        drafts[draftKey()] = text
    }

    private fun draftKey(): String = _activeId.value ?: "new:${_activeProjectId.value ?: ""}"

    private fun stashDraft() {
        drafts[draftKey()] = _input.value
    }

    fun addAttachment(uri: Uri) {
        if (_pendingAttachments.value.size >= MediaStore.MAX_IMAGES) {
            _error.value = "Up to ${MediaStore.MAX_IMAGES} images per message."
            return
        }
        viewModelScope.launch {
            try {
                val attachment = withContext(Dispatchers.IO) {
                    MediaStore.importImage(getApplication(), uri)
                }
                _pendingAttachments.update { it + attachment }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: "Couldn't attach that image."
            }
        }
    }

    fun addAttachment(bitmap: Bitmap) {
        if (_pendingAttachments.value.size >= MediaStore.MAX_IMAGES) {
            _error.value = "Up to ${MediaStore.MAX_IMAGES} images per message."
            return
        }
        viewModelScope.launch {
            try {
                val attachment = withContext(Dispatchers.IO) {
                    MediaStore.importBitmap(getApplication(), bitmap)
                }
                _pendingAttachments.update { it + attachment }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: "Couldn't attach that photo."
            }
        }
    }

    fun removeAttachment(attachmentId: String) {
        val attachment = _pendingAttachments.value.firstOrNull { it.id == attachmentId } ?: return
        _pendingAttachments.update { list -> list.filterNot { it.id == attachmentId } }
        viewModelScope.launch(Dispatchers.IO) {
            MediaStore.delete(getApplication(), attachment)
        }
    }

    private fun clearAttachments() {
        val attachments = _pendingAttachments.value
        _pendingAttachments.value = emptyList()
        if (attachments.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                attachments.forEach { MediaStore.delete(getApplication(), it) }
            }
        }
    }

    // ---------- model catalog ----------

    fun refreshModels() {
        val provider = _provider.value
        val key = _apiKey.value
        if (key.isBlank() && provider.requiresKey) {
            _models.value = emptyList()
            return
        }
        if (provider == Provider.Custom && _baseUrl.value.isBlank()) {
            _models.value = emptyList()
            return
        }
        if (!provider.hasModelCatalog) {
            _models.value = emptyList()
            catalogStale = false
            return
        }
        if (catalogLoading) return
        catalogLoading = true
        viewModelScope.launch {
            try {
                val fetched = OpenRouter.fetchModels(key, provider, _baseUrl.value)
                val sorted = sortModels(fetched)
                _models.value = sorted
                catalogStale = false
                if (sorted.isNotEmpty() && sorted.none { it.id == _selectedModelId.value }) {
                    val preferred = sorted.firstOrNull { it.id.startsWith("anthropic/") }
                        ?: sorted.firstOrNull { it.id.equals(provider.defaultModel, ignoreCase = true) }
                        ?: sorted.first()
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
        fun isClaude(m: OpenRouterModel) =
            m.provider.contains("Anthropic", ignoreCase = true) ||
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
        if ((trimmed.isEmpty() && _pendingAttachments.value.isEmpty()) || _generating.value) return
        val provider = _provider.value
        if (_apiKey.value.isBlank() && provider.requiresKey) {
            _error.value = "Add your ${provider.label} API key in Settings first."
            return
        }
        if (provider.allowsCustomBaseUrl && _baseUrl.value.isBlank() && provider == Provider.Custom) {
            _error.value = "Set the server URL in Settings first."
            return
        }
        if (catalogStale && _models.value.isEmpty()) {
            refreshModels()
        }

        val existing = _activeId.value?.takeIf { id -> _conversations.value.any { it.id == id } }
        if (existing == null) {
            val convo = Conversation(
                id = UUID.randomUUID().toString(),
                title = trimmed.take(60).ifBlank { "Image" },
                messages = emptyList(),
                updatedAt = System.currentTimeMillis(),
                projectId = _activeProjectId.value,
            )
            _conversations.update { it + convo }
            _activeId.value = convo.id
            linkSessionToConversation(convo.id)
            drafts.remove(draftKey())
        }

        val modelId = resolveModelId()
        val attachments = _pendingAttachments.value
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            content = trimmed,
            modelId = modelId,
            attachments = attachments,
        )
        val assistantMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "assistant",
            content = "",
            modelId = modelId,
        )

        val newMessages = _messages.value + userMsg + assistantMsg
        commitMessages(newMessages)
        _input.value = ""
        drafts[draftKey()] = ""
        _pendingAttachments.value = emptyList()

        startGeneration(messages = newMessages, modelId = modelId, assistantMsg = assistantMsg)
    }

    /** Re-sends the user turn that produced [errorMessageId], replacing the failed reply. */
    fun retry(errorMessageId: String) {
        if (_generating.value) return
        val list = _messages.value
        val index = list.indexOfFirst { it.id == errorMessageId }
        if (index <= 0) return
        val base = list.take(index)
        if (base.none { it.role == "user" }) return
        val provider = _provider.value
        if (_apiKey.value.isBlank() && provider.requiresKey) {
            _error.value = "Add your ${provider.label} API key in Settings first."
            return
        }
        if (provider.allowsCustomBaseUrl && _baseUrl.value.isBlank() && provider == Provider.Custom) {
            _error.value = "Set the server URL in Settings first."
            return
        }

        val failed = list[index]
        val modelId = failed.modelId?.takeIf { it.isNotBlank() } ?: resolveModelId()
        val assistantMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "assistant",
            content = "",
            modelId = modelId,
        )
        commitMessages(base + assistantMsg)
        startGeneration(messages = base + assistantMsg, modelId = modelId, assistantMsg = assistantMsg)
    }

    /** Falls back to a usable model when the saved selection vanished from the catalog. */
    private fun resolveModelId(): String {
        val models = _models.value
        if (models.isEmpty()) return _selectedModelId.value
        val selected = models.firstOrNull { it.id == _selectedModelId.value }
        if (selected != null) return selected.id
        val fallback = models.firstOrNull { it.id.startsWith("anthropic/") } ?: models.first()
        setSelectedModel(fallback.id)
        _error.value = "That model is no longer listed — switched to ${fallback.name}."
        return fallback.id
    }

    private suspend fun buildTurns(messages: List<ChatMessage>): List<ChatTurn> =
        withContext(Dispatchers.IO) {
            messages
                .filter { !it.isError && (it.content.isNotBlank() || it.attachments.isNotEmpty()) }
                .map { message ->
                    ChatTurn(
                        role = message.role,
                        content = message.content,
                        imageDataUrls = message.attachments.mapNotNull {
                            MediaStore.dataUrl(getApplication(), it)
                        },
                    )
                }
        }

    private fun startGeneration(
        messages: List<ChatMessage>,
        modelId: String,
        assistantMsg: ChatMessage,
    ) {
        _generating.value = true
        generationId = assistantMsg.id
        activeCall = null

        viewModelScope.launch {
            val turns = try {
                buildTurns(messages.dropLast(1))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                finishGeneration(assistantMsg.id)
                markFailed(
                    assistantMsg.id,
                    "ATTACHMENT",
                    e.message ?: "Couldn't read one of the attached images.",
                )
                return@launch
            }
            if (generationId != assistantMsg.id) return@launch
            val systemTurns = buildList {
                if (_systemPrompt.value.isNotBlank()) add(ChatTurn("system", _systemPrompt.value))
                SkillStore.promptFor(_skills.value)?.let { add(ChatTurn("system", it)) }
                _sessions.value.firstOrNull { it.id == _activeSessionId.value }?.let {
                    add(ChatTurn("system", sessionSystemPrompt(it)))
                }
            }
            val payload = if (systemTurns.isEmpty()) turns else systemTurns + turns

            activeCall = OpenRouter.streamChat(
                _apiKey.value,
                modelId,
                payload,
                effort = _effort.value.name.lowercase(),
                provider = _provider.value,
                baseUrl = _baseUrl.value,
                callback = object : OpenRouter.StreamCallback {
                    override fun onToken(token: String) {
                        if (generationId != assistantMsg.id) return
                        _messages.update { list ->
                            list.map {
                                if (it.id == assistantMsg.id) it.copy(content = it.content + token) else it
                            }
                        }
                        // Mirroring every token into the conversations list
                        // recomposes the whole shell; the chat screen reads
                        // _messages, so a throttled mirror is enough.
                        val now = System.currentTimeMillis()
                        if (now - lastConversationSyncAt >= CONVERSATION_SYNC_INTERVAL_MS) {
                            lastConversationSyncAt = now
                            syncActiveConversation()
                        }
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
    }

    private fun finishGeneration(id: String) {
        if (generationId == id) {
            generationId = null
            activeCall = null
            _generating.value = false
            lastConversationSyncAt = 0L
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
            } else if (msg != null) {
                _messages.update { list ->
                    list.map { if (it.id == id) it.copy(stopped = true) else it }
                }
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
                            title = newTitle.ifBlank { "Image" },
                            messages = newList,
                            updatedAt = System.currentTimeMillis(),
                            projectId = convo.projectId ?: _activeProjectId.value,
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
                if (convo.id == convoId) {
                    convo.copy(messages = list, updatedAt = System.currentTimeMillis())
                } else {
                    convo
                }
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
        /**
         * The model is called Claude, and nothing more — no identity claims.
         * Editable in Settings.
         */
        const val DEFAULT_SYSTEM_PROMPT = "Your name is Claude."

        const val PREFS_NAME = "claudeskin_prefs"
        const val PREF_PROVIDER = "provider_id"
        const val PREF_CONNECTOR_GITHUB = "connector_github_pat"
        const val PREF_CONNECTOR_GITHUB_LOGIN = "connector_github_login"
        const val PREF_CONNECTOR_DRIVE = "connector_drive_token"
        const val PREF_CONNECTOR_DRIVE_USER = "connector_drive_user"
        const val PREF_CONNECTOR_MCP_URL = "connector_mcp_url"
        const val PREF_CONNECTOR_MCP_TOKEN = "connector_mcp_token"
        const val PREF_CONNECTOR_MCP_NAME = "connector_mcp_name"
        const val PREF_API_KEY = "openrouter_api_key"
        const val PREF_USER_NAME = "user_name"
        const val PREF_MODEL = "openrouter_model"
        const val PREF_EFFORT = "reasoning_effort"
        const val PREF_RESPONSE_SERIF = "response_serif"
        const val PREF_SYSTEM_PROMPT = "system_prompt"

        /** Streaming replies mirror into the conversations list at most this fast. */
        const val CONVERSATION_SYNC_INTERVAL_MS = 400L
    }
}
