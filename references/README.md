# Reference library

Material collected to reverse-engineer Claude's mobile skin. Everything here is
reference-only; none of it ships inside the APK.

## Counts

| Collection | Files | What it shows |
| --- | ---: | --- |
| `appstore-localized/` | 126 | App Store screenshots for 21 storefronts (iPhone 6.9" + iPad) |
| `play-localized/` | 56 | Google Play screenshots across locales |
| `official-ios/` | 18 | Official Anthropic iOS shots |
| `google-play/` | 16 | Google Play (US) phone/tablet shots |
| `saasui/` | 24 | SaaS-UI teardown shots |
| `appscreens/` | 8 | AppsScreens gallery |
| `aptoide-android/` | 8 | Aptoide Android listing |
| `uiland/` | 7 | Uiland gallery |
| `appstore/` | 6 | App Store (US) hero shots |
| `anthropic-press/` | 5 | Anthropic press kit imagery |
| `closeups/` | 6 | Crops used while matching color/typography (composer, header, bubble, empty state, drawer, artifact card) |
| **Screenshots subtotal** | **280** | |
| `video-frames/` | 144 | 24 frames per clip, for motion/interaction reference |
| **Grand total** | **424** | |

## Videos (`videos/`, 58 MB)

| File | Duration | Source |
| --- | ---: | --- |
| `claude-iphone-tutorial-first4min.mp4` | 4:00 | YouTube `Gy1jSeSzAhk` |
| `claude-mobile-howto.mp4` | 1:29 | YouTube `0m7D9P2LENo` |
| `claude-official-apps-promo.mp4` | 1:00 | YouTube `h7bzy7NXbjI` |
| `claude-voice-android-short.mp4` | 0:39 | YouTube `ZUg9uD9Kjyk` |
| `claude-voice-mode-guide.mp4` | 1:44 | YouTube `7-hpN4WmEk8` |
| `claude-voice-mode-tutorial.mp4` | 3:24 | YouTube `kNtPoL6EgYk` |

Frames were extracted at roughly even intervals with `ffmpeg`; folder names match
the clip names.

## Design tokens sampled from these references

| Token | Value |
| --- | --- |
| Background | `#FAF9F5` |
| User bubble | `#F0EEE6` |
| Accent / starburst | `#D97757` |
| Primary text | `#262624` |
| Muted text | `#6F6B62` |
| Control surfaces | `#F1EFE9` |
| Hairlines | `#E4E1D8` |

## Current UI facts captured (2026 skin)

- No centered title in chat; left circular hamburger, right white pill with
  new-chat and overflow.
- Empty state: orange 16-ray starburst, serif time-of-day greeting, no chips.
- Composer: white rounded card, `+` circle, model pill, mic circle, dark voice
  button when empty, orange send when text is present. Disclaimer underneath.
- Drawer: Chats/Projects/Code/Artifacts/Dispatch/Cowork, Recents, account row,
  dark "New chat" pill.

## Provenance

Downloaded from public App Store / Google Play listings, Anthropic's press site,
SaaS-UI, AppsScreens, Aptoide, Uiland, and public YouTube walkthroughs. Trademarks
and screenshots remain the property of their respective owners.
