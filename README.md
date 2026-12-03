# ClaudeSkin

An Android app that reproduces **Claude's Material 3 Expressive Android skin** —
bottom tab bar, composer, model wheel, sidebar, Projects, Code and Artifacts —
with a real backend: **your own OpenRouter API key**.

> The product layer is fake (no Anthropic account, no subscription). The interface
> follows Anthropic's November 2026 Android redesign, and replies stream from
> whichever OpenRouter model you pick.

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
- **Model picker** — searchable bottom sheet over the full OpenRouter catalog
  (`GET /api/v1/models`, text-output models only). Anthropic models pinned first,
  provider, context length and free badges, checkmark on the active model.
- **Settings** — OpenRouter key stored only in app-private `SharedPreferences`,
  default model, catalog reload, Claude-styled text field.
- **Errors** — typed OpenRouter exceptions keep the HTTP status and upstream
  error code/provider, rendered as assistant error cards with Retry / Change model.
- **Persistence** — conversations saved as JSON in app-private storage; partial
  replies are kept when you stop or switch chats.
- **Phone-first** — portrait-locked, controls resize for narrow screens.

## Install the APK

The prebuilt debug APK is at:

```
app/build/outputs/apk/debug/app-debug.apk
```

A byte-identical copy sits at `ClaudeSkin-1.5.apk` in the repo root:

```bash
adb install -r ClaudeSkin-1.5.apk
```

Or copy the APK to the phone and open it (allow "install unknown apps" for your
file manager). Debug-signed, so no Play Store or special certificate is needed.

## First run

1. Launch **Claude**.
2. Open the sidebar (top-left button) → **Settings**.
3. Paste an OpenRouter key from <https://openrouter.ai/settings/keys> and tap
   **Load models**.
4. Pick a default model (Claude models are pinned to the top).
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

Verify with `./gradlew testDebugUnitTest lintDebug` (40 tests: Markdown parsing,
request building, list/scroll logic, and Robolectric screenshot renders of every
screen).

## Project layout

```
app/src/main/java/com/claudeskin/app/
  MainActivity.kt              edge-to-edge host
  data/OpenRouter.kt           OkHttp SSE client, typed errors, model catalog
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
