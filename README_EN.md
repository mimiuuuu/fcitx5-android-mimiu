# fcitx5-android-mimiu

<p align="center">
  <strong>Streamlined fork of fcitx5-android 0.1.3 with 26-key CJK layout, intuitive gestures &amp; modern day/night themes</strong>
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
| **Horizontal Candidates & Floating Preedit** | **1-Step Lockable Symbol Panel** |
| <img src="docs/screenshots/candidates.png" alt="Horizontal Candidates" width="380" /> | <img src="docs/screenshots/symbol-panel.png" alt="Lockable Symbol Panel" width="380" /> |
| **Dedicated Emoji & Kaomoji Panel** | **Interactive Live Height Resize** |
| <img src="docs/screenshots/emoji-panel.png" alt="Emoji & Kaomoji Panel" width="380" /> | <img src="docs/screenshots/height-resize.png" alt="Live Keyboard Height Resize" width="380" /> |

---

## Key Customizations

- **Unified 26-Key CJK Layout & `TopCenter` Sub-Symbols**
  - Consistent 26-key layout across Chinese Pinyin, English, Japanese (`Anthy`), and Korean (`Hangul`) with centered top sub-symbols (`TopCenter`) on letter keys.
  - Japanese adds the prolonged sound mark key (`ー`) to the right of `L` on row 2; Japanese and Korean share a streamlined 6-key bottom row (`?123 | ☺ | ,/、 | Space | ./。 | ↵`), paired with a compact 9-key numpad with common math/punctuation sidebars.
  - In Chinese composing mode, the bottom-left `123` key dynamically switches to `'` (Pinyin syllable separator).
- **Intuitive Gestures & Popups**
  - **Swipe-up on letter keys**: commits the key's `TopCenter` sub-symbol immediately (cleanly committing active preedit first if composing).
  - **Long-press 3-option popup bar**: `[ Upper | SubSymbol | Lower ]` horizontal selector with default focus centered on the sub-symbol.
  - **Spacebar left/right swipe**: switches active non-English languages (`CN / JP / KR`), or cycles enabled IMEs (configurable back to cursor movement or disabled).
  - **Dedicated `中/英` key**: commits raw ASCII preedit cleanly when toggling back to English mid-composition.
- **1-Step Lockable Symbol Panel**
  - Direct access from `符` / `?123` / `符号` with a categorized left sidebar (`最近`, `中文`, `英文`, `表情`, `网络`, `数学`, `序号`, `箭头`, `特殊`, `全角`), lock toggle (`🔒`) for continuous multi-symbol entry, page up/down, repeatable backspace, and Return button.
- **Minimal Top Toolbar & Dedicated Emoji / Kaomoji Panel**
  - Idle toolbar focuses on essentials: `📋 Clipboard`, `☺ Emoji`, `↕ Keyboard Height`, and `∨ Hide`.
  - Dedicated **Emoji / 颜文字** panel with 8-column Emoji / 3-column Kaomoji scrolling, `最近` history section, synced bottom category bar, and a floating `[ ⌫ | ➢ ]` capsule.
- **Interactive Live Keyboard Height Adjustment**
  - Tap `↕` on the toolbar to drag the top handle smoothly up/down or step `−` / `+` / `重置` directly over the live keyboard.
- **Horizontally Scrollable Candidates with Lazy Paging**
  - Smooth horizontal `RecyclerView` candidate strip with bold highlighted primary candidate and incremental `fcitx.getCandidates(offset, 32)` paging, while preserving `∨` full-screen expand.
- **Modern Day/Night Themes + Time-Based Auto Switching**
  - Built-in **`ModernLight`** and **`ModernDark`** themes with `7dp` rounded keycaps and clear visual hierarchy.
  - **`Follow system time for day/night`** enabled by default: automatically switches to `darkModeTheme` during `19:00–07:00` and `lightModeTheme` during `07:00–19:00` independently of Android's system dark mode toggle.

---

## Installation & Plugins

> [!IMPORTANT]
> Because this fork keeps `applicationId = org.fcitx.fcitx5.android` for official plugin compatibility while using its own signing key, it **cannot be installed side-by-side with or over the official release**.  
> Back up your dictionaries/settings and uninstall official `fcitx5-android` before installing this APK.

1. Download and install the latest `arm64-v8a` Release APK from [**Releases**](https://github.com/mimiuuuu/fcitx5-android-mimiu/releases).
2. Optionally install official `0.1.3` plugins for Japanese / Korean:
   - Japanese Romaji: `plugin-anthy`
   - Korean 2-bulsik: `plugin-hangul`
3. Enable **Fcitx5** in Android's Languages & Input settings and add desired input methods (*English*, *Pinyin*, *Anthy*, *Hangul*).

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
3. **Automated release**: push any `v*` tag (e.g. `git tag v0.1.3-c1 && git push origin v0.1.3-c1`) to automatically build, generate `SHA256SUMS.txt`, and publish a GitHub Release.

### 3. Local CLI Build

Requires JDK 17+, Android SDK/NDK, CMake `3.31.6`, `extra-cmake-modules`, and `gettext` (see [`build-logic/convention/src/main/kotlin/Versions.kt`](build-logic/convention/src/main/kotlin/Versions.kt)):

```bash
./gradlew :app:assembleRelease -PbuildABI=arm64-v8a
```

Output APK is generated in `app/build/outputs/apk/release/`.

---

## License

Licensed under **LGPL-2.1-or-later**, matching upstream [**fcitx5-android**](https://github.com/fcitx5-android/fcitx5-android) and [**Fcitx5**](https://github.com/fcitx/fcitx5). See [`LICENSE`](LICENSE).
