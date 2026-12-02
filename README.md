# ClaudeSkin

An Android app that reproduces **Claude's mobile skin** — chat, composer, model
picker, drawer, history and settings — with a real backend: **your own OpenRouter
API key**.

> The product layer is fake (no Anthropic account, no subscription). The interface
> is a faithful Compose rebuild of Claude's 2026 Android/iPhone skin, and replies
> stream from whichever OpenRouter model you pick.

## Features

- **Chat** — cream `#FAF9F5` canvas, serif assistant prose, right-aligned user
  bubbles (`#F0EEE6`), Markdown rendering with copyable code cards, rotating
  starburst "thinking" indicator, rotating starburst while tokens stream, smart
  auto-scroll to the bottom of long replies, and in-chat error cards with the
  upstream error code plus a Retry action.
- **Empty state** — orange 16-ray Claude starburst and a serif time-of-day
  greeting.
- **Composer** — white rounded card with `+` button, model pill, mic button, and
  a dark voice button that becomes an orange send arrow when you type. Stop
  button cancels an in-flight response. Disclaimer underneath.
- **Top bar** — circular hamburger on the left, white pill with new-chat and
  overflow on the right. Overflow menu is anchored under the overflow button and
  restyled with Claude colors (no default Material surfaces).
- **Drawer** — Claude wordmark, Chats/Projects/Code/Artifacts/Dispatch/Cowork,
  Recents, local account row, dark "New chat" pill. Unimplemented sections show a
  toast.
- **Model picker** — searchable bottom sheet over the **full OpenRouter catalog**
  (`GET /api/v1/models`, text-output models only). Anthropic models pinned first,
  provider + free badge on each row, checkmark on the active model. Includes a
  refresh action when the catalog fails to load.
- **Settings** — OpenRouter key stored only in app-private `SharedPreferences`,
  default model, catalog reload, Claude-styled text field.
- **Errors** — typed OpenRouter exceptions keep the HTTP status and the upstream
  error code/provider, and both transport failures and model-upstream failures are
  rendered as assistant error cards ("Couldn't reach the model" with the code and
  detail, Retry / Change model actions) instead of silently dropping the reply.
- **Persistence** — conversations saved as JSON in app-private storage; partial
  replies are kept when you stop or switch chats.
- **Launch** — themed splash with the Claude mark.
- **Phone-first** — portrait-locked, with controls that resize for narrow screens.

## Install the APK

The prebuilt debug APK is at:

```
app/build/outputs/apk/debug/app-debug.apk
```

For convenience, a byte-identical copy sits at `ClaudeSkin-1.2.apk` in the repo
root. Side-load it over USB:

```bash
adb install -r ClaudeSkin-1.2.apk
```

Or copy the APK to the phone and open it (allow "install unknown apps" for your
file manager). Debug-signed, so no Play Store or special certificate is needed.

## First run

1. Launch **Claude**.
2. Open the drawer (top-left button) → **Settings**.
3. Paste an OpenRouter key from <https://openrouter.ai/settings/keys> and tap
   **Load models**.
4. Pick a default model (Claude models are pinned to the top).
5. Go back and chat. Responses stream token-by-token.

## Build from source

Requirements: JDK 17+, Android SDK with platform 35, Gradle 8.9, AGP 8.7.3,
Kotlin 2.0.21.

```bash
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64

./gradlew assembleDebug
```

On this aarch64 build host, `gradle.properties` points `android.aapt2FromMavenOverride`
at the qemu-wrapped `aapt2` (`/opt/aapt2-qemu/aapt2`). Remove that line on a normal
x86_64/arm64 host or point it at a native `aapt2`.

Run static checks with `gradle lintDebug` and unit-test compilation with
`gradle compileDebugKotlin`.

## Project layout

```
app/src/main/java/com/claudeskin/app/
  MainActivity.kt              edge-to-edge host
  data/OpenRouter.kt           OkHttp SSE client, typed error exceptions, model catalog
  data/ChatModels.kt           ChatMessage / Conversation / OpenRouterModel
  theme/ClaudeTheme.kt         colors, shapes, typography
  ui/ClaudeApp.kt              scaffold, top bar, navigation, overflow
  ui/ClaudeChatScreen.kt       message list, empty state, composer
  ui/ClaudeMarkdown.kt         Markdown + code cards
  ui/ClaudeDrawer.kt           navigation drawer
  ui/ClaudeModelSheet.kt       searchable model picker
  ui/ClaudeSettingsScreen.kt   API key + default model
  ui/ClaudeStarburst.kt        Canvas starburst mark
  ui/ClaudeViewModel.kt        state, persistence, streaming
references/                    reference library + manifest (not packaged)
```

## Limitations

- "Skin only": Projects, Code, Artifacts, Dispatch, Cowork, attachments, and
  voice mode are visual affordances and show a toast.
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
colors and the UI facts the build targets. All reference media remains the
property of its owners and is excluded from the APK.
