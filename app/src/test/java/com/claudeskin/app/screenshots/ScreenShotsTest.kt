package com.claudeskin.app.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.claudeskin.app.data.ChatMessage
import com.claudeskin.app.data.CodeSession
import com.claudeskin.app.data.Conversation
import com.claudeskin.app.data.OpenRouterModel
import com.claudeskin.app.data.Project
import com.claudeskin.app.theme.ClaudeTheme
import com.claudeskin.app.ui.ClaudeArtifactsScreen
import com.claudeskin.app.ui.ClaudeCodeScreen
import com.claudeskin.app.ui.RecentSheetContent
import com.claudeskin.app.ui.ClaudeTabBar
import com.claudeskin.app.ui.Effort
import com.claudeskin.app.ui.EffortSheetContent
import com.claudeskin.app.ui.PlusSheetContent
import com.claudeskin.app.ui.RecentRow
import com.claudeskin.app.ui.Tab
import com.claudeskin.app.ui.ClaudeChatScreen
import com.claudeskin.app.ui.ClaudeDrawer
import com.claudeskin.app.ui.ClaudeModelSheet
import com.claudeskin.app.ui.ClaudeProjectsScreen
import com.claudeskin.app.data.Provider
import com.claudeskin.app.data.ProviderModel
import com.claudeskin.app.ui.ClaudeSettingsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenShotsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val model = OpenRouterModel(
        id = "anthropic/claude-sonnet-5.5",
        name = "Anthropic: Claude Sonnet 5.5",
        provider = "Anthropic",
        contextLength = 200_000,
        supportsImages = true,
    )

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1),
            view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private val sampleMarkdown = """
        Here's how the parser behaves now. It keeps **bold**, *italics*, `inline code`,
        and [links](https://example.com) intact while streaming.

        ## What changed

        1. Smart scrolling — the list only follows when you're at the bottom.
        2. Real attachments — images are downscaled before upload.

        > Quotes render with a rule on the left instead of italics soup.

        | Feature | State |
        | --- | --- |
        | Tables | Working |
        | Artifacts | Working |

        ```kotlin
        fun greet(name: String): String {
            return "Hello, ${'$'}name"
        }
        ```
    """.trimIndent()

    private val conversations = listOf(
        Conversation(
            id = "c1",
            title = "Rewrite the onboarding copy",
            updatedAt = System.currentTimeMillis() - 60_000,
            messages = listOf(
                ChatMessage("m1", "user", "Can you tighten this onboarding copy?", modelId = model.id),
                ChatMessage("m2", "assistant", sampleMarkdown, modelId = model.id),
            ),
        ),
        Conversation(
            id = "c2",
            title = "Kotlin coroutine question",
            updatedAt = System.currentTimeMillis() - 3_600_000,
            messages = listOf(ChatMessage("m3", "user", "How do flows work?", modelId = model.id)),
        ),
    )

    private fun chatScreen(withBar: Boolean = false) {
        rule.setContent {
            ClaudeTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.weight(1f),
                    ) {
                ClaudeChatScreen(
                    messages = conversations[0].messages,
                    generating = false,
                    input = "",
                    pendingAttachments = emptyList(),
                    onInputChange = {},
                    onSend = {},
                    onStop = {},
                    onRetry = {},
                    selectedModel = model,
                    onModelClick = {},
                    needsApiKey = false,
                    onOpenSettings = {},
                    onNotice = {},
                    onOpenPlus = {},
                    onRemoveAttachment = {},
                    onModelLongPress = {},
                )
                    }
                    if (withBar) {
                        ClaudeTabBar(selected = Tab.Chat, onSelect = {}, onLongPress = {})
                    }
                }
            }
        }
    }

    @Test
    fun chatWithMarkdown() {
        chatScreen(withBar = true)
        shot("chat-markdown")
    }

    @Test
    fun chatEmpty() {
        rule.setContent {
            ClaudeTheme {
                ClaudeChatScreen(
                    messages = emptyList(),
                    generating = false,
                    input = "",
                    pendingAttachments = emptyList(),
                    onInputChange = {},
                    onSend = {},
                    onStop = {},
                    onRetry = {},
                    selectedModel = model,
                    onModelClick = {},
                    needsApiKey = false,
                    onOpenSettings = {},
                    onNotice = {},
                    onOpenPlus = {},
                    onRemoveAttachment = {},
                )
            }
        }
        shot("chat-empty")
    }

    @Test
    fun drawer() {
        rule.setContent {
            ClaudeTheme {
                ClaudeDrawer(
                    open = true,
                    conversations = conversations,
                    activeId = "c1",
                    onNewChat = {},
                    onSelectChat = {},
                    onClose = {},
                    onOpenSettings = {},
                    onRenameChat = { _, _ -> },
                    onDeleteChat = {},
                )
            }
        }
        shot("drawer")
    }

    @Test
    fun projects() {
        rule.setContent {
            ClaudeTheme {
                ClaudeProjectsScreen(
                    projects = listOf(
                        Project("p1", "Onboarding revamp", updatedAt = System.currentTimeMillis(), pinned = true),
                        Project("p2", "Wedding site", updatedAt = System.currentTimeMillis() - 86_400_000),
                    ),
                    conversations = conversations,
                    onBack = {},
                    onCreate = {},
                    onOpen = {},
                    onRename = { _, _ -> },
                    onDelete = {},
                )
            }
        }
        shot("projects")
    }

    @Test
    fun artifacts() {
        rule.setContent {
            ClaudeTheme {
                ClaudeArtifactsScreen(
                    conversations = conversations,
                    onBack = {},
                    onOpenConversation = {},
                )
            }
        }
        shot("artifacts")
    }

    @Test
    fun settings() {
        rule.setContent {
            ClaudeTheme {
                ClaudeSettingsScreen(
                    provider = Provider.OpenRouter,
                    apiKey = "sk-or-v1-abcdef0123456789",
                    userName = "Trevor",
                    onUserNameChange = {},
                    baseUrl = "",
                    onProviderChange = {},
                    onApiKeyChange = {},
                    onBaseUrlChange = {},
                    models = listOf(model),
                    selectedModelId = model.id,
                    onRefreshModels = {},
                    onOpenModelPicker = {},
                    onBack = {},
                )
            }
        }
        shot("settings")
    }

    @Test
    fun settingsWithProviders() {
        rule.setContent {
            ClaudeTheme {
                ClaudeSettingsScreen(
                    provider = Provider.Ollama,
                    apiKey = "",
                    userName = "Trevor",
                    onUserNameChange = {},
                    baseUrl = "http://192.168.1.10:11434/v1",
                    onProviderChange = {},
                    onApiKeyChange = {},
                    onBaseUrlChange = {},
                    models = listOf(model),
                    selectedModelId = model.id,
                    onRefreshModels = {},
                    onOpenModelPicker = {},
                    onBack = {},
                )
            }
        }
        shot("settings-providers")
    }

    @Test
    fun paidModelWarnsBeforeSwitching() {
        val paid = ProviderModel(
            id = "anthropic/claude-sonnet-5.5",
            name = "Claude Sonnet 5.5",
            provider = "Anthropic",
            isFree = false,
            promptPerMillion = 3.0,
            completionPerMillion = 15.0,
        )
        val free = ProviderModel(
            id = "meta/llama-free",
            name = "Llama Free",
            provider = "Meta",
            isFree = true,
        )
        var picked: String? = null
        rule.setContent {
            ClaudeTheme {
                ClaudeModelSheet(
                    visible = true,
                    models = listOf(paid, free),
                    selectedModelId = "",
                    onSelect = { picked = it },
                    onRefreshModels = {},
                    onDismiss = {},
                    providerLabel = "OpenRouter",
                    warnOnPaid = true,
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Claude Sonnet 5.5").performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithText("This model costs money").fetchSemanticsNodes().isNotEmpty())
        assertEquals(null, picked)
        rule.onNodeWithText("Use anyway").performClick()
        rule.waitForIdle()
        assertEquals("anthropic/claude-sonnet-5.5", picked)

        picked = null
        rule.onNodeWithText("Llama Free").performClick()
        rule.waitForIdle()
        assertEquals("meta/llama-free", picked)
    }

    @Test
    fun freeOnlyFilterHidesPaidModels() {
        val paid = ProviderModel(
            id = "anthropic/claude-sonnet-5.5",
            name = "Claude Sonnet 5.5",
            provider = "Anthropic",
            isFree = false,
            promptPerMillion = 3.0,
        )
        val free = ProviderModel(id = "meta/llama-free", name = "Llama Free", provider = "Meta", isFree = true)
        rule.setContent {
            ClaudeTheme {
                ClaudeModelSheet(
                    visible = true,
                    models = listOf(paid, free),
                    selectedModelId = "",
                    onSelect = {},
                    onRefreshModels = {},
                    onDismiss = {},
                    providerLabel = "OpenRouter",
                    warnOnPaid = true,
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Free only").performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithText("Claude Sonnet 5.5").fetchSemanticsNodes().isEmpty())
        assertTrue(rule.onAllNodesWithText("Llama Free").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun codeTab() {
        rule.setContent {
            ClaudeTheme {
                ClaudeCodeScreen(
                    sessions = listOf(
                        CodeSession(
                            id = "s1",
                            title = "Fix onboarding crash",
                            repo = "takies/claudeskin",
                            branch = "fix/onboarding",
                        ),
                        CodeSession(
                            id = "s2",
                            title = "Artifact parser",
                            repo = "takies/claudeskin",
                            branch = "main",
                        ),
                    ),
                    conversations = conversations,
                    onCreateSession = { _, _, _, _ -> },
                    onOpenSession = {},
                    onRenameSession = { _, _ -> },
                    onDeleteSession = {},
                    onEditInstructions = { _, _ -> },
                    onOpenChat = {},
                )
            }
        }
        shot("code-tab")
    }

    @Test
    fun plusSheet() {
        rule.setContent {
            ClaudeTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.claudeskin.app.theme.ClaudeCream),
                    contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
                ) {
                    PlusSheetContent(
                        onCamera = {},
                        onPhotos = {},
                        onFiles = {},
                        onProjects = {},
                        onConnectors = {},
                        onSkills = {},
                        onModel = {},
                        onUnavailable = {},
                    )
                }
            }
        }
        shot("plus-sheet")
    }

    @Test
    fun effortSheet() {
        rule.setContent {
            ClaudeTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.claudeskin.app.theme.ClaudeCream),
                    contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
                ) {
                    EffortSheetContent(effort = Effort.Medium, onSelect = {})
                }
            }
        }
        shot("effort-sheet")
    }

    @Test
    fun recentSheet() {
        rule.setContent {
            ClaudeTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.claudeskin.app.theme.ClaudeCream),
                    contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
                ) {
                    RecentSheetContent(
                        tab = Tab.Projects,
                        rows = listOf(
                            RecentRow("p1", "Onboarding revamp", "2h"),
                            RecentRow("p2", "Wedding site", "1d"),
                        ),
                        onOpen = {},
                    )
                }
            }
        }
        shot("recent-sheet")
    }

    @Test
    fun tabBarProjects() {
        rule.setContent {
            ClaudeTheme {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.claudeskin.app.theme.ClaudeCream),
                    contentAlignment = androidx.compose.ui.Alignment.BottomCenter,
                ) {
                    ClaudeTabBar(selected = Tab.Projects, onSelect = {}, onLongPress = {})
                }
            }
        }
        shot("tab-bar")
    }

    @Test
    fun layoutBoundsAreSane() {
        chatScreen(withBar = true)
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().size
        val tabs = Tab.entries.map { tab ->
            val node = rule.onNodeWithContentDescription(tab.label).fetchSemanticsNode()
            val b = node.boundsInRoot
            println(
                "TAB ${tab.label} bounds=${b.left.toInt()},${b.top.toInt()}," +
                    "${b.right.toInt()},${b.bottom.toInt()} root=${root.width}x${root.height}",
            )
            b
        }
        tabs.forEach { b ->
            check(b.left >= 0f && b.right <= root.width) { "tab overflows horizontally: $b" }
            check(b.bottom <= root.height) { "tab overflows vertically: $b" }
        }
        val composer = rule.onNodeWithText("Reply to Claude").fetchSemanticsNode().boundsInRoot
        println("COMPOSER ${composer.left.toInt()},${composer.top.toInt()},${composer.right.toInt()},${composer.bottom.toInt()}")
        check(composer.bottom <= tabs.first().top) { "composer overlaps the tab bar" }
    }

    @Test
    fun artifactsWithPages() {
        val withPage = listOf(
            Conversation(
                id = "c3",
                title = "Landing page",
                updatedAt = System.currentTimeMillis(),
                messages = listOf(
                    ChatMessage(
                        id = "m4",
                        role = "assistant",
                        content = """
                            Here's a page:

                            ```html
                            <!-- Pricing page -->
                            <!doctype html>
                            <html><body><h1>Pricing</h1><p>Simple plans.</p></body></html>
                            ```

                            And the query:

                            ```sql
                            select plan, count(*) from subscriptions group by plan;
                            ```
                        """.trimIndent(),
                        modelId = model.id,
                    ),
                ),
            ),
        ) + conversations
        rule.setContent {
            ClaudeTheme {
                ClaudeArtifactsScreen(
                    conversations = withPage,
                    onOpenConversation = {},
                )
            }
        }
        shot("artifacts-pages")
    }

    @Test
    fun artifactFiltersStayOnScreen() {
        rule.setContent {
            ClaudeTheme {
                ClaudeArtifactsScreen(
                    conversations = conversations,
                    onOpenConversation = {},
                )
            }
        }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().size
        listOf("All", "Text").forEach { label ->
            val b = rule.onNodeWithText(label, substring = true).fetchSemanticsNode().boundsInRoot
            println("FILTER $label ${b.left.toInt()},${b.top.toInt()},${b.right.toInt()},${b.bottom.toInt()}")
            check(b.right <= root.width) { "$label chip overflows: $b" }
            check(b.bottom <= root.height) { "$label chip below the fold: $b" }
        }
    }
}
