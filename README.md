# ClaudeSkin

An Android app that reproduces **Claude's Material 3 Expressive Android skin** —
bottom tab bar, composer, model wheel, sidebar, Projects, Code and Artifacts —
with a real backend: **your own key for OpenRouter, Anthropic, OpenAI, Gemini,
Groq, Mistral, DeepSeek, xAI, Together, Perplexity, Z.ai, DeepInfra, Ollama or
any OpenAI-compatible server**.

> The product layer is fake (no Anthropic account, no subscription). The interface
> follows Anthropic's November 2026 Android redesign, and replies stream from
> whichever OpenRouter model you pick.

## What's new in 2.4

- **Code sessions actually attach now.** Starting a new session (or reopening one
  from the Code tab) no longer dropped you into a plain chat with the session
  silently detached — `openSession` was setting the active session and then
  immediately clearing it when it created the session's chat. The session chip
  now shows in the composer area and its repo/branch/instructions really are
  sent with every message.
- **Sessions survive app restarts with their chat**: relaunching restores the
  active session alongside the last conversation, so the chip is there on
  reopen instead of only after tapping the session again.
- **Theme consistency pass**: the Skills screen's out-of-place floating button
  is now the same dark "New skill" header pill the Code screen uses, and the
  skill and MCP-tool dialogs match the app's cream 24dp dialog style with
  white bordered fields.

## What's new in 2.3

- **Skills are real.** Write reusable instruction packs (name + instructions),
  toggle them on or off, and every enabled skill is folded into the system
  prompt on each generation — after the global prompt, before a code session's.
  They persist in `skills.json` on device. The old "Not in this local skin"
  stub in the + menu is gone.
- **Custom MCP connectors.** Connect any Streamable-HTTP MCP server (endpoint
  URL + optional bearer token), list its tools, then tap a tool and run it with
  a JSON-arguments dialog — the result is attached to your message like a file.
  Sessions are kept across calls and re-initialized transparently when a server
  expires them.
- The Connectors row now reads "GitHub, Drive & MCP" instead of listing only
  the first two.

## What's new in 2.2

- **Streaming no longer flashes the screen.** Two causes fixed: message items
  animated their placement with a bouncy spring on every token while the reply
  grew and the list scrolled (now only fade in/out remain), and the stream used
  to mirror every token into the conversations list, recomposing the whole
  shell dozens of times a second (now throttled to ~2.5×/second — the chat
  itself still types token-by-token, and the final state is always saved).

## What's new in 2.1

**Connectors are real**, and the shell stops fighting itself.

- **Connectors** (the + menu no longer shrugs): connect **GitHub** with a
  personal access token and browse repos → branches → files, or connect
  **Google Drive** with an OAuth access token (`drive.readonly`) and pick from
  your recent files. Tapping a text file merges its contents into your message,
  exactly like the on-device file flow; credentials live in app-private storage,
  masked while typing, and disconnect removes them. (Real Google account OAuth
  needs your own registered client ID, so Drive takes a token you mint yourself.)
- **System prompt in Settings.** The default is exactly one sentence —
  "Your name is Claude." — a name, not an identity claim; edit or clear it and
  it rides along as a system message with every generation. Code sessions add
  their repo/branch/instructions prompt on top.
- **Auto-scroll calmed down.** One rule instead of two competing scroll
  effects: your own send always jumps to the latest, the streaming reply
  follows token-by-token only while you're parked at the bottom, and reading an
  earlier answer is never interrupted. The jump-to-latest chip still works.
- **Drawer slimmed down.** The sidebar is chats and settings only — Projects,
  Code and Artifacts live in the bottom tab bar, not both places.

## What's new in 2.0

Code sessions finally work like a coding workspace, and three more vendors are
one key away.

- **Code mode works.** A session's repo, branch and new **standing instructions**
  no longer get dropped into the composer — they are sent as a **system prompt
  with every message** in the session's chat, like a per-session CLAUDE.md. The
  prompt tells the model to answer like a coding partner: complete runnable code
  in fenced blocks, minimal edits, honest about what it can't see.
- **Sessions stay attached.** Opening a session creates or reopens its linked
  chat; starting a new chat or picking another conversation cleanly leaves the
  session, and re-selecting a session's chat restores it (the session chip above
  the composer shows repo and branch again).
- **Instructions are editable** from the session's overflow menu, and the
  new-session dialog takes them up front (stack, conventions, what to focus on).
- **Three more providers** (22 total): **Perplexity** (Sonar models that search
  the live web and cite sources; fixed model list, no catalog call), **Z.ai**
  (Zhipu's GLM family) and **DeepInfra** (cheap serverless open models plus
  Claude models) — all through the OpenAI-compatible surface, keys and defaults
  remembered per provider as before.

## What's new in 1.9

- **Eight more providers**: Cerebras, Fireworks AI, Hugging Face (the Inference
  Providers router), Moonshot Kimi, Alibaba Qwen (DashScope compatible mode),
  NVIDIA NIM, Cohere and SambaNova. All speak the OpenAI-compatible surface the
  skin already uses, so keys, catalogs and streaming just work; settings keep a
  key and default model per provider as before.

## What's new in 1.8

A fidelity and correctness pass: the empty state, the composer and the reply
actions now match the redesigned app, and a batch of long-standing bugs is gone.

- **Empty state matches the real one**: a serif "Welcome" ("Welcome back" when
  you already have chats) under the illustration, with the two chips the real app
  shows — **Chat with Claude**, which focuses the composer, and a model chip that
  reads like "Sonnet 5.5 Medium" (model + effort) and opens the model picker.
- **"Reply to Claude"** is the composer placeholder once a conversation has
  messages; "Chat with Claude" stays for the empty state, as in the real app.
- **Copy under every finished reply** — the same quiet copy affordance the real
  app puts beneath a response, with a Copied confirmation that resets.
- **Top-right compose starts a fresh chat outside any project**; previously it
  silently kept you inside the last opened project.
- **Markdown fixes**: single-dash table dividers (`|-|-|`) now parse, and fenced
  blocks only close on a fence of the same character at least as long as the
  opener (a `~~~` block no longer ends at a ```` ``` ```` line, and ```` ```` ````
  code containing ``` survives).
- **Settings tells the truth**: the About card shows the real versionName, and
  keyless providers (Ollama, Custom) no longer display "Create a key at …".
- **Add files** accepts any text-based type (Markdown, CSV, YAML, TOML, XML,
  JSON) and the sheet no longer promises PDFs it can't read.
- Code-card Copy resets to its label after two seconds, and deprecated icon
  imports were swapped for their AutoMirrored versions.

## What's new in 1.7

This release closes the gap between the skin and the real app: typography, icons
and the details the November redesign added.

- **Bundled faces instead of system defaults.** Assistant prose is now Source
  Serif 4 (with a real italic for the greeting), chrome and labels are Inter, and
  code is JetBrains Mono. All three are variable fonts on the weight axis, so
  nothing is synthetically bolded, and optical sizing keeps 13sp text from
  looking thin. Claude's own Copernicus and Styrene are not redistributable, so
  these are the closest open faces; the scale, tracking and 17/28sp body rhythm
  follow the real thing.
- **Display type at weight 400** with negative tracking, as Anthropic sets it,
  instead of the semibold headings the earlier builds used.
- **Hand-drawn line icons** for the top bar and composer — hamburger, compose,
  plus, microphone and the send arrow are strokes drawn to the app's own
  geometry rather than Material glyphs.
- **Empty state redrawn**: the citrus-and-hand line illustration sits above the
  greting, and the salutation's time word is set in serif italic.
- **Projects tab gets Pinned and All**, with a search box on the same row as the
  segment control. Long-press-free: the card's overflow menu can pin or unpin,
  and pinned projects carry an orange label above their chat count.
- **Response font setting.** Settings now has Serif and Sans for Claude's replies
  (interface text stays sans), saved across launches — matching the font picker
  the real app shipped with the redesign.
- **"Add to chat" sheet wording** now reads Camera, Photos, Add files, Add to
  project, Research, Connectors, Skills, Model, in that order.

## What's new in 1.6

- **Nineteen providers, one skin.** OpenRouter plus Anthropic, OpenAI, Google
  Gemini, Groq, Mistral, DeepSeek, xAI, Together, Cerebras, Fireworks AI,
  Hugging Face, Moonshot Kimi, Alibaba Qwen, NVIDIA NIM, Cohere, SambaNova,
  Ollama and any custom OpenAI-compatible endpoint. Keys, base URLs and default models are remembered
  per provider, so switching between a hosted API and a server on your desk
  doesn't wipe anything.
- **Native Anthropic protocol** — Claude keys speak the Messages API directly
  (typed content blocks, base64 images, system prompts folded out of the message
  list), not through a compatibility shim.
- **Spend warning on OpenRouter.** Model rows now carry real list prices
  ("$3 in · $15 out" per million tokens). Tapping a paid model opens a
  confirmation that names the model, its price and the fact that every message
  bills your OpenRouter account; free models skip the warning. A Free-only
  filter hides paid models entirely, and Settings keeps a standing reminder.
- **Release build.** `assembleRelease` now minifies and signs a ~1.6 MB APK for
  side-loading alongside the debug build.

## What's new in 1.5

- **Artifacts, finished.** Every code block from every chat, split into four kinds
  (Web, Code, Data, Text) with filter chips that carry live counts and a search
  field that matches the title, the chat name, the language or the code itself.
- **Artifact preview** — full-screen viewer with a Preview/Code toggle. HTML and
  SVG render in a locked-down `WebView` (JavaScript, file and content access all
  off); everything else falls back to a styled document body. Copy, Share and Chat
  sit in the viewer header.
- **Inline artifact chips** in chat under each finished reply, opening the same
  viewer without leaving the conversation.
- **Code tab is session-based now** — create a session with a title, repo and
  branch; each card shows those as chips and offers Continue chat / Start session,
  with rename and delete in the overflow. Sessions persist in `code_sessions.json`,
  the first message of a session chat gets a preamble describing the repo and
  branch, and a session chip with Leave appears above the composer while you are
  inside one.
- **Artifact ordering** follows the newest chat, so the list matches what you just
  made.

## What's new in 1.4

- **Four-tab bottom bar** (Chat, Projects, Code, Artifacts) in a floating
  Material 3 Expressive pill under the composer, swipeable, with a long-press on
  any tab opening that section's recent items.
- **Motion system** built on the Material 3 Expressive spring tokens: slightly
  under-damped spatial springs for movement, critically damped effect springs for
  opacity and colour, sized fast/default/slow. Tab selection, drawer, sheets,
  message entrance and the jump-to-latest chip all read from it.
- **New `+` menu** — Camera, Photos, Files, Projects, Connectors, Skills, Model.
- **Effort picker** — long-press the model chip to set Low/Medium/High reasoning
  effort; sent to OpenRouter as `reasoning.effort`.
- **Sidebar search moved to the bottom**, where a thumb can reach it.
- **Predictive back** enabled in the manifest.

## Features

- **Chat** — cream `#FAF9F5` canvas, serif assistant prose, right-aligned user
  bubbles (`#F0EEE6`), Markdown rendering (headings, lists, quotes, tables, rules,
  inline code, clickable links), copyable code cards, rotating starburst while
  tokens stream, smart follow-scroll that leaves you alone when you scroll up, and
  in-chat error cards with the upstream error code plus Retry.
- **Bottom navigation** — Chat / Projects / Code / Artifacts, swipe or tap, with
  recent-item sheets on long press. Hidden while the keyboard is up so the
  composer stays anchored.
- **Composer** — white rounded card with `+`, model pill (tap for the picker,
  long-press for effort), mic, and a dark voice button that becomes an orange send
  arrow when you type. Up to four images per message, camera capture, text files
  folded into the draft, stop button, disclaimer underneath.
- **Attachments** — images are downscaled to 1568 px, EXIF-rotated, stored in
  app-private storage and sent as data URLs to vision models.
- **Voice mode** — `SpeechRecognizer` sheet with live partials; the result lands
  in the composer.
- **Projects** — create, rename, delete, and keep chats inside a project.
- **Artifacts** — code blocks collected across chats, split by kind, searchable,
  with a sandboxed preview, copy, share and jump-to-source.
- **Chat management** — search across titles and message text, day-grouped
  recents, long-press to rename or delete, drafts preserved when switching chats.
- **Code tab** — named sessions with a repo and branch, openable as a chat, plus
  loose code chats; honest that on-device sessions need Anthropic's cloud.
- **Model picker** — searchable bottom sheet over the active provider's catalog
  (`GET /models`, text-output models only). Provider, context length, image
  support, list price or Free badge, free-only filter, checkmark on the active
  model, and a paid-model confirmation on OpenRouter.
- **Settings** — provider chips, one key per provider stored only in app-private
  `SharedPreferences`, server URL for local or custom endpoints, default model per
  provider, catalog reload.
- **Errors** — typed exceptions keep the HTTP status and upstream error
  code/provider, rendered as assistant error cards with Retry / Change model.
- **Appearance** — Source Serif 4 for replies (or Inter, your choice in Settings),
  Inter for chrome, JetBrains Mono for code, all bundled; display sizes set at
  weight 400 with negative tracking.
- **Projects** — Pinned and All views, search by name, pin from the card menu.
- **Persistence** — conversations saved as JSON in app-private storage; partial
  replies are kept when you stop or switch chats.
- **Phone-first** — portrait-locked, controls resize for narrow screens.

## Providers

| Provider | Endpoint | Notes |
| --- | --- | --- |
| OpenRouter | `openrouter.ai/api/v1` | prices and free flags from its catalog |
| Anthropic | `api.anthropic.com/v1` | native Messages API, `x-api-key` + `anthropic-version` |
| OpenAI | `api.openai.com/v1` | |
| Google Gemini | `generativelanguage.googleapis.com/v1beta/openai` | OpenAI-compatible surface |
| Groq | `api.groq.com/openai/v1` | |
| Mistral | `api.mistral.ai/v1` | |
| DeepSeek | `api.deepseek.com/v1` | |
| xAI | `api.x.ai/v1` | |
| Together | `api.together.xyz/v1` | |
| Cerebras | `api.cerebras.ai/v1` | wafer-scale speed, generous free tier |
| Fireworks AI | `api.fireworks.ai/inference/v1` | |
| Hugging Face | `router.huggingface.co/v1` | the Inference Providers router |
| Moonshot Kimi | `api.moonshot.ai/v1` | |
| Alibaba Qwen | `dashscope-intl.aliyuncs.com/compatible-mode/v1` | DashScope compatible mode |
| NVIDIA NIM | `integrate.api.nvidia.com/v1` | |
| Cohere | `api.cohere.ai/compatibility/v1` | OpenAI-compatible surface |
| SambaNova | `api.sambanova.ai/v1` | |
| Ollama | your machine, `:11434/v1` | no key; set the LAN address in Settings |
| Custom | any `/v1` | vLLM, LM Studio, LiteLLM, a proxy |

Reasoning effort (long-press the model chip) is sent as `reasoning.effort` and is
only attached on OpenRouter, because other providers reject unknown fields; the
Anthropic path ignores it in favour of its own `max_tokens` budget.

## Install the APK

Two builds are produced:

| Build | Path | Size | Use |
| --- | --- | --- | --- |
| Release | `app/build/outputs/apk/release/app-release.apk` | ~2 MB | everyday side-loading |
| Debug | `app/build/outputs/apk/debug/app-debug.apk` | ~17 MB | inspecting, logcat |

Copies sit in the [`APKs/`](APKs/) folder — every released version, oldest to
newest, one per release going forward:

```bash
adb install -r APKs/ClaudeSkin-2.4.apk          # release, minified
adb install -r APKs/ClaudeSkin-2.4-debug.apk    # debug
```

Or copy the APK to the phone and open it (allow "install unknown apps" for your
file manager). Both are signed with the standard Android debug key, so they
update each other in place; that key is fine for side-loading but is not a
Play Store identity.

## First run

1. Launch **Claude**.
2. Open the sidebar (top-left button) → **Settings**.
3. Pick a provider chip. OpenRouter, Anthropic, OpenAI, Gemini, Groq, Mistral,
   DeepSeek, xAI and Together each want their own key; Ollama and Custom endpoint
   want a server URL instead. Keys are stored on the device only.
4. Tap **Reload models**, then pick a default model. On OpenRouter, models marked
   Free cost nothing; anything else shows its per-million price and warns before
   you switch.
5. Go back and chat. Responses stream token-by-token.

## Build from source

Requirements: JDK 17+, Android SDK with platform 35, Gradle 8.9, AGP 8.7.3,
Kotlin 2.0.21.

```bash
export ANDROID_HOME=$HOME/android-sdk
export ANDROID_SDK_ROOT=$HOME/android-sdk
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64

./gradlew assembleDebug
```

Verify with `./gradlew testDebugUnitTest lintDebug` (84 tests: Markdown parsing,
request building for both wire protocols, catalog parsing and pricing, connector
and MCP wire parsing, skills prompting, list and scroll logic, and Robolectric
renders of every screen plus the paid-model confirmation). Build the release APK
with `./gradlew assembleRelease`.

## Project layout

```
app/src/main/java/com/claudeskin/app/
  MainActivity.kt              edge-to-edge host
  data/Providers.kt            provider catalogue, model pricing and free flags
  data/OpenRouter.kt           OkHttp SSE client for both protocols, model catalogs
  data/Markdown.kt             parser + artifact extraction
  data/MediaStore.kt           image import, downscale, data URLs, text files
  data/ChatModels.kt           ChatMessage / Conversation / Project / Attachment
  theme/ClaudeTheme.kt         colors, shapes, typography
  ui/ClaudeApp.kt              scaffold, pager, pushed screens, overflow
  ui/ClaudeTabBar.kt           M3 Expressive tab bar + recent sheets
  ui/ClaudeMotion.kt           spring tokens
  ui/ClaudeSheets.kt           plus menu, effort picker, shared sheet chrome
  ui/ClaudeChatScreen.kt       message list, empty state, composer, voice entry
  ui/ClaudeMarkdown.kt         Markdown renderer with clickable links
  ui/ClaudeDrawer.kt           history sidebar
  ui/ClaudeProjectsScreen.kt   projects list + detail
  ui/ClaudeArtifactsScreen.kt  artifact list + viewer
  ui/ClaudeCodeScreen.kt       code tab
  ui/ClaudeModelSheet.kt       searchable model picker
  ui/ClaudeVoiceSheet.kt       speech recognition sheet
  ui/ClaudeSettingsScreen.kt   API key + default model
  ui/ClaudeViewModel.kt        state, persistence, streaming
app/src/test/java/com/claudeskin/app/
  data/…                       parser and request tests
  ui/UiLogicTest.kt            grouping, scroll, naming
  screenshots/                 Robolectric renders to build/screenshots
references/                    reference library + manifest (not packaged)
```

## Limitations

- **Dispatch and Cowork** need Anthropic's cloud and stay as honest
  "not available in a local skin" notices.
- **Claude Code device sessions** can't be started without an Anthropic account;
  the Code tab explains that and offers a coding chat instead.
- **Connectors and Skills** are listed in the `+` menu but require an Anthropic
  account, so they explain themselves rather than pretending.
- Light theme only.
- One conversation is generated at a time; switching chats stops the stream and
  keeps the partial reply.
- Batch and non-text OpenRouter endpoints are hidden from the picker.
- Streaming relies on OpenRouter's SSE format; failures surface as in-chat error
  cards with retry instead of being swallowed.

## References

`references/` holds 280 screenshots (App Store/Google Play localized listings,
Anthropic press, SaaS-UI, AppsScreens, Aptoide, Uiland) plus 144 frames from six
public walkthrough videos. See `references/README.md` for counts, sources, sampled
colors and the UI facts the build targets. The 1.4 navigation and motion work, and the 1.5 artifacts/code work, also
draws on Material 3 Expressive motion guidance
(<https://m3.material.io/styles/motion/overview/specs>) and coverage of the
November 2026 redesign
(<https://www.androidheadlines.com/2026/11/claude-android-material-3-expressive-redesign.html>,
<https://www.ithinkdiff.com/claude-mobile-app-redesign-tab-bar-code-sessions/>).
All reference media remains the property of its owners and is excluded from the
APK.
