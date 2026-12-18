# fcitx5-android-mimiu

<p align="center">
  <strong>基于 fcitx5-android 0.1.3 的精简定制版 · 26 键中/英/日/韩布局、直觉手势与现代日夜主题</strong>
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-LGPL--2.1--or--later-blue.svg" alt="License: LGPL-2.1-or-later" /></a>
  <a href="https://github.com/fcitx5-android/fcitx5-android/releases/tag/0.1.3"><img src="https://img.shields.io/badge/Upstream-fcitx5--android%200.1.3-2ea44f.svg" alt="Upstream 0.1.3" /></a>
  <a href="https://github.com/mimiuuuu/fcitx5-android-mimiu/releases"><img src="https://img.shields.io/github/v/release/mimiuuuu/fcitx5-android-mimiu?include_prereleases&label=Release" alt="Release" /></a>
</p>

<p align="center">
  <strong>简体中文</strong> | <a href="README_EN.md">English</a>
</p>

---

基于开源输入法框架 [**fcitx5-android**](https://github.com/fcitx5-android/fcitx5-android) 稳定版 **`0.1.3`**（`048f581c`）进行的 UI 与交互层二次开发。  
本项目**借鉴百度输入法 v12.7.5.1 的 26 键布局与高频操作习惯**进行了精简重制——去除广告、冗余浮窗与联网组件，专注于纯净、跟手、完全离线的日常多语种输入体验。

> **零 C++ 核心改动 · 原生兼容官方日韩插件**  
> 所有定制代码均严格收敛在 Kotlin UI / 手势 / 主题层与 Android XML 资源中，未修改任何底层 C++ 引擎及 JNI 接口。应用包名（`org.fcitx.fcitx5.android`）与插件 ABI 接口（`0.1`）保持不变，可直接配合官方 `0.1.3` 的 **`plugin-anthy`**（日语罗马音）和 **`plugin-hangul`**（韩语两套式）插件使用。

---

## 界面预览

| ModernLight（浅色 26 键） | ModernDark（深色 26 键） |
| :---: | :---: |
| <img src="docs/screenshots/modern-light.png" alt="ModernLight 26-key" width="380" /> | <img src="docs/screenshots/modern-dark.png" alt="ModernDark 26-key" width="380" /> |
| **横向候选词栏 & 悬浮拼音** | **一步直达可锁定符号面板** |
| <img src="docs/screenshots/candidates.png" alt="Horizontal Candidates" width="380" /> | <img src="docs/screenshots/symbol-panel.png" alt="Lockable Symbol Panel" width="380" /> |
| **Emoji / 颜文字独立面板** | **实时拖拽键盘高度调节** |
| <img src="docs/screenshots/emoji-panel.png" alt="Emoji & Kaomoji Panel" width="380" /> | <img src="docs/screenshots/height-resize.png" alt="Live Keyboard Height Resize" width="380" /> |

---

## 主要优化特性

- **统一 26 键多语种布局 & 顶部居中副符号（`TopCenter`）**
  - 中 / 英 / 日 / 韩 26 键统一视觉规范，字母键顶部居中清晰标注上滑副符号。
  - 日语（Anthy）模式在第二行 `L` 右侧独立提供长音符键 `ー`；日 / 韩底行精简为 6 键（`?123 | ☺ | ,/、 | Space | ./。 | ↵`）；内置 9 键数字键盘（配常用运算与标点侧栏）。
  - 中文拼音组字过程中，左下角 `123` 自动切换为拼音分词符 `'`。
- **直觉化输入手势**
  - **字母键上滑**：直接上屏顶部副符号（处于拼音 / 罗马音 / 韩文组字状态时先平滑确认当前候选，再输入符号）。
  - **字母键长按三选一弹窗**：横向 `[ 大写 | 副符号 | 小写 ]` 快速选择条（默认居中选中副符号）。
  - **空格左右滑动切语言**：横向滑动空格键在已启用的中 / 日 / 韩输入法之间快速切换（亦可在设置中切回移动光标或关闭）。
  - **独立 `中/英` 切换键**：拼音组字中途点击切英文，自动将当前已键入 ASCII 字母按原样上屏，无需退格重打。
- **一步直达的可锁定分类符号面板**
  - 点击 `符` / `?123` / `符号` 直接进入左右分栏符号面板，内置 10 类常用符号（`最近` / `中文` / `英文` / `表情` / `网络` / `数学` / `序号` / `箭头` / `特殊` / `全角`）。
  - 支持底栏 **🔒 锁定连续输入**、上下翻页、长按连续退格与一键返回。
- **极简顶部工具栏 & 独立 Emoji / 颜文字面板**
  - 顶部空闲工具栏仅保留高频功能：**剪贴板 📋**、**表情 ☺**、**键盘高度 ↕** 与 **收起 ∨**。
  - 独立 **Emoji / 颜文字** 面板：支持 8 列 Emoji 与 3 列颜文字纵向浏览、自动记录 `最近` 使用、底部分类直达联动高亮与右下悬浮 `[ ⌫ | ➢ ]` 胶囊按钮。
- **实时键盘高度调节**
  - 点击工具栏 `↕` 在真实键盘上方弹出半透明调节浮层，支持**直接上下拖动顶部手柄**或使用 `−` / `+`（1% 步进）与 `重置` 调整高度并即时生效。
- **横向可滑动候选词栏**
  - 候选词与联想词条支持流畅左右滑动浏览、高亮主候选、按需分页懒加载（`fcitx.getCandidates`），同时保留右侧 `∨` 展开完整候选页。
- **现代日夜主题 + 跟随系统时间自动切换**
  - 内置高对比度现代主题 **`ModernLight`** 与 **`ModernDark`**（默认 `7dp` 圆角键帽与按键边框，可在主题设置中自由微调）。
  - 默认开启 **`跟随系统时间切换日夜模式`**：在 **19:00–次日 07:00** 自动启用深色主题，**07:00–19:00** 自动启用浅色主题（不依赖 Android 系统全局深色开关）。

---

## 安装与插件配合

> [!IMPORTANT]
> 由于本定制版保留了原包名 `org.fcitx.fcitx5.android` 以兼容官方插件，但采用独立签名密钥，**无法与官方版共存或直接覆盖安装**。  
> 若手机已安装官方版小企鹅输入法，请先在设置中备份词库/配置并卸载官方版，再安装本项目 APK。

1. 前往 [**Releases**](https://github.com/mimiuuuu/fcitx5-android-mimiu/releases) 下载最新 `arm64-v8a` Release APK 并安装。
2. 如需日语 / 韩语输入，直接安装官方 `0.1.3` 对应插件即可自动识别：
   - 日语 26 键罗马音：`plugin-anthy`
   - 韩语 26 键两套式：`plugin-hangul`
3. 在系统「语言与输入法」中启用 **小企鹅输入法**，并在 App 内的「输入法」菜单添加需要使用的语言（如 *English*、*拼音*、*Anthy*、*韩文*）。

---

## 构建说明

### 1. 克隆仓库（含子模块）

```bash
git clone --recursive https://github.com/mimiuuuu/fcitx5-android-mimiu.git
cd fcitx5-android-mimiu
```

### 2. GitHub Actions 云端签名编译与自动发版（推荐）

仓库内置工作流 [`.github/workflows/build-arm64.yml`](.github/workflows/build-arm64.yml)：

1. 在仓库的 **Settings → Secrets and variables → Actions** 中配置签名 Secrets（未配置时仍可编译，但产物为未签名 APK）：
   - `SIGN_KEY_BASE64`：`.jks` / `.keystore` 文件的 Base64 编码内容
   - `SIGN_KEY_ALIAS`：密钥别名
   - `SIGN_KEY_PWD`：密钥库与密钥密码
2. **手动构建**：进入 **Actions → Build & Release arm64-v8a APK → Run workflow** 下载 Artifact。
3. **自动发版**：推送 `v*` 标签（例如 `git tag v0.1.3-c1 && git push origin v0.1.3-c1`），自动签名构建并发布 GitHub Release（附带 APK 与 `SHA256SUMS.txt`）。

### 3. 本地命令行编译

<details>
<summary>展开查看本地构建环境要求（Ubuntu / Windows MSYS2 / macOS）</summary>

- **JDK**：17 或 21
- **Android SDK & NDK**：Platform / Build-Tools 35–36、CMake `3.31.6`、Android NDK（详见 [`build-logic/convention/src/main/kotlin/Versions.kt`](build-logic/convention/src/main/kotlin/Versions.kt)）
- **系统构建依赖**：`extra-cmake-modules`、`gettext`（提供 `msgfmt`）

```bash
# 如需同时签名，可通过环境变量传入 SIGN_KEY_FILE / SIGN_KEY_ALIAS / SIGN_KEY_PWD
./gradlew :app:assembleRelease -PbuildABI=arm64-v8a
```

生成路径：`app/build/outputs/apk/release/`。

</details>

---

## 开源协议与致谢

- 本项目遵循上游 [**fcitx5-android**](https://github.com/fcitx5-android/fcitx5-android) 与 [**Fcitx5**](https://github.com/fcitx/fcitx5) 的开源协议（**LGPL-2.1-or-later**），详见 [`LICENSE`](LICENSE)。
- 感谢 Fcitx5 与 fcitx5-android 全体维护者及贡献者。本项目仅在键盘布局与交互效率上借鉴并简化了百度输入法 v12.7.5.1 的使用逻辑，所有定制代码均为开源 Kotlin 原创实现，不包含任何第三方闭源组件或专有资源。
