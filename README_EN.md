# fcitx5-android-mimiu

<p align="center">
  <strong>Streamlined fork of fcitx5-android 0.1.3 with 26-key CJK layout, non-obtrusive feedback, JP/EN refinements &amp; modern day/night themes</strong>
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-LGPL--2.1--or--later-blue.svg" alt="License: LGPL-2.1-or-later" /></a>
  <a href="https://github.com/fcitx5-android/fcitx5-android/releases/tag/0.1.3"><img src="https://img.shields.io/badge/Upstream-fcitx5--android%200.1.3-2ea44f.svg" alt="Upstream 0.1.3" /></a>
  <a href="https://github.com/mimiuuuu/fcitx5-android-mimiu/releases"><img src="https://img.shields.io/github/v/release/mimiuuuu/fcitx5-android-mimiu?include_prereleases&label=Release" alt="Release" /></a>
</p>

<p align="center">
  <a href="README.md">简体中文</a> | <strong>English</strong>
</p>

---

Forked from [`fcitx5-android/fcitx5-android`](https://github.com/fcitx5-android/fcitx5-android) at stable release **`0.1.3`** (`048f581c`), licensed under **LGPL-2.1-or-later**.

Inspired by the **Baidu IME v12.7.5.1** 26-key layout and gesture ergonomics—streamlined and cleanly reimplemented on top of Fcitx5 with zero ads, telemetry, or bloat.

> **Zero C++ Core Changes · 100% Official Plugin Compatibility**  
> All customizations live strictly inside the Kotlin UI, gesture, theme, and Android XML resource layers. Both `applicationId` (`org.fcitx.fcitx5.android`) and plugin ABI (`0.1`) remain untouched, keeping full compatibility with official `0.1.3` **`plugin-anthy`** (Japanese Romaji) and **`plugin-hangul`** (Korean 2-bulsik).

---

## Screenshots

| ModernLight (Day 26-Key) | ModernDark (Night 26-Key) |
| :---: | :---: |
| <img src="docs/screenshots/modern-light.png" alt="ModernLight 26-key" width="380" /> | <img src="docs/screenshots/modern-dark.png" alt="ModernDark 26-key" width="380" /> |
| **Page-by-Page Candidates & Floating Preedit** | **4-Column Borderless Expanded Grid** |
| <img src="docs/screenshots/candidates.png" alt="Page-by-Page Candidates" width="380" /> | <img src="docs/screenshots/expanded-candidates.png" alt="4-Column Expanded Candidates" width="380" /> |
| **Languages & Plugins Panel (🌐+)** | **Aligned 5-Column 9-Key Numpad** |
| <img src="docs/screenshots/language-panel.png" alt="Languages and Plugins Panel" width="380" /> | <img src="docs/screenshots/numpad.png" alt="Aligned 9-Key Numpad" width="380" /> |
| **1-Step Lockable Symbol Panel** | **Dedicated Emoji & Kaomoji Panel** |
| <img src="docs/screenshots/symbol-panel.png" alt="Lockable Symbol Panel" width="380" /> | <img src="docs/screenshots/emoji-panel.png" alt="Emoji & Kaomoji Panel" width="380" /> |

<details>
<summary>More preview (Interactive Live Keyboard Height Resize)</summary>
<p align="center">
  <img src="docs/screenshots/height-resize.png" alt="Live Keyboard Height Resize" width="380" />
</p>
</details>

---

## Key Customizations

- **Unified 26-Key CJK Layout & Aligned 9-Key Numpad**
  - Consistent 26-key layout across Chinese Pinyin, English, Japanese (`Anthy`), and Korean (`Hangul`) with `TopCenter` sub-symbols and compact vertically centered punctuation pairs (`,`/`!` & `.`/`?`).
  - Japanese adds the prolonged sound mark (`ー`) to the right of `L` on row 2 with a dedicated 6-key bottom row (`?123 | あ/ア | 、 | Space | 。 | ↵`); Korean uses `?123 | ☺ | , | Space | . | ↵`.
  - Aligned 5-column 9-key numpad (`0` strictly centered beneath `2 / 5 / 8`); in Chinese composing mode, bottom-left `123` dynamically becomes `'` (Pinyin separator).
- **Everyday Chinese Pinyin Dictionaries & Out-of-the-Box Defaults**
  - **Bundled `rime-ice` + `web-slang` dictionaries**: CI compiles ~876k curated everyday Chinese phrases from `rime-ice` (`base + ext`, with gentle additive weights in `[-2.0, 0.0]` calibrated for `libime`'s LM scoring) alongside `web-slang`, replacing noisy Wikipedia titles from `zhwiki` while cutting APK size by ~18.7 MB.
  - **Tuned Pinyin defaults**: auto-enables predictions (`PredictionSize = 30`), 3-sentence candidates, `WordCandidateLimit = 30`, `LongWordLengthLimit = 2` (partial long-word completion from 3 syllables), `Learning`, `PartialFinal` / `Inner` / `InnerShort` / `NG_GN` / `VE_UE`, and native `QWERTY` layout correction on first launch.
- **Responsive Key Feedback & Intuitive Gestures**
  - **Snappy touch animations, anti-drop touch handling & 2-state Caps Lock**: tightened press (`25ms/65ms`), highlight fade (`55ms`), and preview bubble (`45ms`) timings; widened fast-typing thumb drift tolerance while preserving long slide-away cancel; enables `vivoKeypressWorkaround` across OriginOS (including Android 14+) with key-gap fallback and full multi-touch `ACTION_CANCEL` cleanup; Caps uses a direct `None ↔ Lock` toggle across EN/CN with dynamic letter sizing.
  - **Android 14+ password & dismiss stability**: skips system IME subtype sync inside password/sensitive fields with guarded error handling, and only calls `finishComposingText()` on keyboard hide when composing text is non-empty to prevent WebView/password-field flicker.
  - **Long-press 3-option popup bar**: `[ Upper | SubSymbol | Lower ]` horizontal selector (default focus centered on the sub-symbol).
  - **Swipe-up on letter keys**: commits the `TopCenter` sub-symbol immediately (cleanly committing active preedit first if composing).
  - **Spacebar left/right swipe & `中/英` key**: switches active languages (`CN / JP / KR`), while `中/英` commits raw ASCII letters cleanly when toggling to English mid-composition.
  - **Backspace long-press swipe-up clear all**: holding Backspace reveals a floating `[ 🗑 上滑清空 ]` pill above the key; sliding up turns it red (`松手清空`) and pauses repeat delete, and releasing clears the entire input field.
- **Japanese (`Anthy`) & English (`androidkeyboard`) Refinements**
  - **Japanese real-time candidates & `あ/ア` kana toggle**: auto-configures `anthy` on first enabled launch (`Multi segment immediate`, `NTriggersToShowCandWin = 1`, `PageSize = 10`, `ShowCandidatesLabel = False`), shows live candidates while typing Romaji, and commits cleanly on candidate tap. The dedicated **`あ / ア`** bottom-row key converts active preedit between Hiragana/Katakana (`F6`/`F7`) mid-composition and toggles idle Hiragana/Katakana mode cleanly.
  - **English word hints & smart spacing**: auto-configures `androidkeyboard` (`EnableWordHint = True`, `EditorControlledWordHint = False`, `InsertSpace = True`, `PageSize = 10`) so word suggestions work even in search bars (passwords remain protected) with automatic inter-word spacing after selecting candidates.
- **Page-by-Page Candidates, Touchable Preedit, In-Window Action Card & 4-Column Expanded Grid**
  - Comment-free candidates (no `(pinyin)` clutter, no vertical dividers) with blue primary highlight during composition, controlled one-page-per-swipe horizontal scrolling, and incremental `fcitx.getCandidates(offset, 32)` paging.
  - **Tap-to-position cursor in floating preedit**: adds `5dp` vertical touch padding for easier thumb tapping; tap anywhere on the floating preedit bar to move the accent-colored cursor directly to that syllable for mid-sentence editing, using an exact L-shaped `TOUCHABLE_INSETS_REGION` so transparent space to the right passes taps cleanly through to the app underneath.
  - **In-window themed candidate long-press card**: long-pressing a candidate displays a centered rounded action card inside the keyboard bounds (forget word / pin as custom phrase) styled with the active day/night theme, replacing Android's native `PopupMenu`.
  - Keeps the candidate bar open for post-commit predictions and automatically turns the right-side button into **Hide Keyboard `▾`** when preedit is empty; tapping `∨` while composing opens the spacious 4-column borderless expanded grid with bottom `[ ↑ | ↓ | ⌫ | 返回 ]`.
- **Rounded-Card 1-Step Lockable Symbol Panel**
  - Direct access from `符` / `?123` / `符号` with a redesigned rounded-card UI: accent-pill left sidebar (`最近`, `中文`, `英文`, `表情`, `网络`, `数学`, `序号`, `箭头`, `特殊`, `全角`, with empty-state hint), elevated rounded symbol cards, rounded bottom controls, lock toggle (`🔒`) for continuous entry, page up/down, and repeatable backspace.
- **Minimal 44dp Toolbar & Quick Utility Panels**
  - Essential toolbar icons: **Clipboard `📋`** (left-aligned suggestion bar), **Emoji / Kaomoji `☺`** (8-col Emoji / 3-col Kaomoji, `最近` history, floating `[ ⌫ | ➢ ]` capsule), **Live Height Resize `↕`**, **26-Key Side Shrink `|←→|`** (live horizontal width adjustment), and **Languages & Plugins `🌐+`** (`LanguageManagerWindow` to inspect, download official `0.1.3` JP/KR plugins, reload, and toggle enabled IMEs).
- **Modern Day/Night Themes + Time-Based Auto Switching**
  - Built-in **`ModernLight`** and **`ModernDark`** themes with `7dp` rounded keycaps.
  - **`Follow system time for day/night`** enabled by default (`19:00–07:00` dark, `07:00–19:00` light) independently of Android's system dark mode toggle.

---

## Installation & Plugins

> [!IMPORTANT]
> Because this fork keeps `applicationId = org.fcitx.fcitx5.android` for official plugin compatibility while using its own signing key, it **cannot be installed side-by-side with or over the official release**.  
> Back up your dictionaries/settings and uninstall official `fcitx5-android` before installing this APK.

1. Download and install the latest `arm64-v8a` Release APK from [**Releases**](https://github.com/mimiuuuu/fcitx5-android-mimiu/releases).
2. Tap **`🌐+ Add language`** on the keyboard toolbar to fetch official `0.1.3` plugins on demand, or install manually:
   - Japanese Romaji: `plugin-anthy`
   - Korean 2-bulsik: `plugin-hangul`
3. Enable **Fcitx5** in Android's Languages & Input settings and enable desired input methods (*English*, *Pinyin*, *Anthy*, *Hangul*).

---

## Build Instructions

### 1. Clone with Submodules

```bash
git clone --recursive https://github.com/mimiuuuu/fcitx5-android-mimiu.git
cd fcitx5-android-mimiu
```

### 2. GitHub Actions Cloud Build & Release

Workflow: [`.github/workflows/build-arm64.yml`](.github/workflows/build-arm64.yml).

1. Add signing secrets under **Settings → Secrets and variables → Actions** (optional for test builds, required for installable signed APKs):
   - `SIGN_KEY_BASE64`: Base64-encoded `.jks` / `.keystore`
   - `SIGN_KEY_ALIAS`: Key alias
   - `SIGN_KEY_PWD`: Store & key password
2. **Manual build**: **Actions → Build & Release arm64-v8a APK → Run workflow**.
3. **Automated release**: push any `v*` tag (e.g. `git tag v0.1.3-c7 && git push origin v0.1.3-c7`) to automatically build, generate `SHA256SUMS.txt`, and publish a GitHub Release.

### 3. Local CLI Build

Requires JDK 17+, Android SDK/NDK, CMake `3.31.6`, `extra-cmake-modules`, `gettext`, and optionally `libime-bin` (`libime_pinyindict` for compiling `rime-ice.dict`; see [`build-logic/convention/src/main/kotlin/Versions.kt`](build-logic/convention/src/main/kotlin/Versions.kt)):

```bash
./gradlew :app:assembleRelease -PbuildABI=arm64-v8a
```

Output APK is generated in `app/build/outputs/apk/release/`.

---

## License

Licensed under **LGPL-2.1-or-later**, matching upstream [**fcitx5-android**](https://github.com/fcitx5-android/fcitx5-android) and [**Fcitx5**](https://github.com/fcitx/fcitx5). See [`LICENSE`](LICENSE).
