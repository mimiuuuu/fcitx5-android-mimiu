# fcitx5-android-mimiu

<p align="center">
  <strong>基于 fcitx5-android 0.1.3 的精简定制版 · 26 键中/英/日/韩布局、防遮挡跟手交互与现代日夜主题</strong>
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
| **翻页式候选词栏 & 悬浮拼音** | **4 列无边框展开候选页** |
| <img src="docs/screenshots/candidates.png" alt="Page-by-Page Candidates" width="380" /> | <img src="docs/screenshots/expanded-candidates.png" alt="4-Column Expanded Candidates" width="380" /> |
| **添加语言与插件面板（🌐+）** | **对齐 5 列 9 键数字键盘** |
| <img src="docs/screenshots/language-panel.png" alt="Languages and Plugins Panel" width="380" /> | <img src="docs/screenshots/numpad.png" alt="Aligned 9-Key Numpad" width="380" /> |
| **一步直达可锁定符号面板** | **Emoji / 颜文字独立面板** |
| <img src="docs/screenshots/symbol-panel.png" alt="Lockable Symbol Panel" width="380" /> | <img src="docs/screenshots/emoji-panel.png" alt="Emoji & Kaomoji Panel" width="380" /> |

<details>
<summary>查看更多预览（实时拖拽键盘高度调节）</summary>
<p align="center">
  <img src="docs/screenshots/height-resize.png" alt="Live Keyboard Height Resize" width="380" />
</p>
</details>

---

## 主要优化特性

- **统一 26 键多语种布局 & 对齐 9 键数字键盘**
  - 中 / 英 / 日 / 韩 26 键统一视觉规范，字母键顶部居中清晰标注上滑副符号（`TopCenter`），底栏 `,`/`!` 与 `.`/`?` 紧凑居中对齐。
  - 日语（Anthy）模式在第二行 `L` 右侧提供长音符键 `ー`，底行采用专属 6 键（`?123 | あ/ア | 、 | Space | 。 | ↵`）；韩语（Hangul）底行为 `?123 | ☺ | , | Space | . | ↵`。
  - 9 键数字键盘采用规范 5 列网格，`0` 键严格居中对齐 `2 / 5 / 8`；中文拼音组字时左下角 `123` 自动切换为分词符 `'`。
- **中文拼音词库与开箱默认配置优化**
  - **内置雾凇拼音日常词库（`rime-ice` + 网络热词）**：CI 构建自动拉取并编译 `rime-ice`（`base + ext` 约 87.6 万条日常现代汉语词条，按 `libime` 叠加打分机制校准为 `[-2.0, 0.0]` 温和词频偏置）与 `web-slang` 网络热词词库，替代百科专名噪点偏多的 `zhwiki`（同时将安装包体积缩减约 18.7 MB）。
  - **开箱即用的拼音默认配置**：首次启动自动开启联想预测（`PredictionSize = 30`）、3 句整句候选、`WordCandidateLimit = 30`、`LongWordLengthLimit = 2`（输入 3 个音节即可联想补全长词）、`Learning`、`PartialFinal` / `Inner` / `InnerShort` / `NG_GN` / `VE_UE` 与原生 `QWERTY` 键盘纠错，兼顾顺滑整句与准确纠偏。
- **跟手按键反馈 & 直觉输入手势**
  - **高速跟手动画、防丢键触控 & 两态大写锁定**：精调按键缩放（`25ms / 65ms`）、按压高亮淡出（`55ms`）与预览气泡动效（`45ms`），放宽快打横向拇指微漂容错并保留长距离滑离取消，同时在全版本 OriginOS（含 Android 14+）默认开启 `vivoKeypressWorkaround` 并补齐键缝触控兜底与多指 `ACTION_CANCEL` 清理；Caps 键采用 `None ↔ Lock` 两态开关（单击锁定连续大写、再点解锁，中英文通用）并动态放大字母显示。
  - **Android 14+ 密码框与收起稳定性加固**：在密码/敏感输入框内跳过系统 IME 子类型同步并捕获异常，收起键盘时仅在存在未提交组合文本时才调用 `finishComposingText()`，避免密码框与 WebView 焦点闪烁或意外断连。
  - **长按三选一弹窗**：长按字母键向上弹出横向 `[ 大写 | 副符号 | 小写 ]` 快速选择条（默认居中选中副符号）。
  - **字母键上滑**：直接上屏顶部副符号（处于组字状态时先平滑确认当前候选再输入符号）。
  - **空格左右滑动切语言 & `中/英` 键**：横向滑动空格键在已启用的中 / 日 / 韩输入法间切换；拼音组字中途点 `中/英` 自动将已键入 ASCII 字母原样上屏。
  - **退格键长按上滑清空**：长按退格连续删除时上方浮现 `[ 🗑 上滑清空 ]` 胶囊；手指上滑后转为红色 **`松手清空`** 并暂停连删，松手一键清空整个输入框。
- **日语（Anthy）& 英文（androidkeyboard）深度优化**
  - **日语实时候选 & `あ/ア` 假名切换**：首次检测到 `anthy` 启用时自动配置 `Multi segment immediate`、`NTriggersToShowCandWin = 1`、`PageSize = 10`、`ShowCandidatesLabel = False`；输入罗马音实时展开候选词，点击候选词直接确认上屏。底行 **`あ / ア`** 键在输入中按 `F7`/`F6` 即时互转片假名/平假名，空闲时切换平假名/片假名输入模式并同步更新键面（片假名模式下直出纯片假名、不自动转汉字）。
  - **英文词联想与智能词间空格**：首次启动自动为 `androidkeyboard` 开启 `EnableWordHint = True`、`EditorControlledWordHint = False`、`InsertSpace = True`、`PageSize = 10`，搜索框等场景同样提供单词补全（密码框保持保护），点选候选词后继续输入自动补空格。
- **翻页式候选词栏、可点击悬浮拼音、长按操作卡片 & 4 列无边框展开页**
  - 去除冗余 `(拼音)` 注解与竖线分隔，组字时高亮首候选词；横向滑动支持受控**按页翻页**与分页懒加载（`fcitx.getCandidates`）。
  - **悬浮拼音条直接点击定位光标**：悬浮拼音条增设上下 `5dp` 触控内边距更易点按，组字时点击任意位置可直接将主题强调色光标移动到对应音节处改字或重选，并通过精确 L 形 `TOUCHABLE_INSETS_REGION` 保持右侧空白区域的点击穿透，不拦截底层 App 按钮。
  - **窗内居中圆角候选词长按卡片**：长按候选词在键盘区内弹出自适应日夜主题的操作卡片（忘记候选词 / 置顶为自定义词组等），点击外部或操作项自动收起，告别系统原生 `PopupMenu` 主题割裂与越界问题。
  - 上屏选词后联想候选栏保持常驻，并在无组字（`preedit` 为空）状态下自动将右侧按钮切换为**收起键盘 `▾`**；组字中点击右侧 `∨` 进入宽松 4 列无边框展开候选网格，搭配底部 `[ ↑ | ↓ | ⌫ | 返回 ]` 操作条。
- **圆角卡片式一步直达可锁定符号面板**
  - 点击 `符` / `?123` / `符号` 进入全新圆角卡片风格符号面板：左侧带蓝色指示条的高亮分类胶囊（`最近` / `中文` / `英文` / `表情` / `网络` / `数学` / `序号` / `箭头` / `特殊` / `全角`，空历史有友好提示），右侧浮起圆角符号卡片与底部圆角功能键，支持 **🔒 锁定连续输入**、上下翻页与长按连续退格。
- **极简 44dp 工具栏 & 快捷功能面板**
  - 顶部工具栏保留高频实用入口：**剪贴板 📋**（触发建议时条目靠左对齐显示）、**表情 ☺**（8 列 Emoji / 3 列颜文字二级面板，含 `最近` 历史与悬浮 `[ ⌫ | ➢ ]`）、**键盘高度 ↕**（实时上下拖动与 1% 步进微调）、**26 键横向收窄 `|←→|`**（单手打字实时调宽）与 **添加语言 🌐+**（面板内一键检测 / 拉取下载官方 `0.1.3` 日韩插件、重载生效与启停切换）。
- **现代日夜主题 + 跟随系统时间自动切换**
  - 内置高对比度现代主题 **`ModernLight`** 与 **`ModernDark`**（默认 `7dp` 圆角键帽与按键边框，可在主题设置中自由微调）。
  - 默认开启 **`跟随系统时间切换日夜模式`**：在 **19:00–次日 07:00** 自动启用深色主题，**07:00–19:00** 自动启用浅色主题（不依赖系统全局深色开关）。

---

## 安装与插件配合

> [!IMPORTANT]
> 由于本定制版保留了原包名 `org.fcitx.fcitx5.android` 以兼容官方插件，但采用独立签名密钥，**无法与官方版共存或直接覆盖安装**。  
> 若手机已安装官方版小企鹅输入法，请先在设置中备份词库/配置并卸载官方版，再安装本项目 APK。

1. 前往 [**Releases**](https://github.com/mimiuuuu/fcitx5-android-mimiu/releases) 下载最新 `arm64-v8a` Release APK 并安装。
2. 如需日语 / 韩语输入，可直接在键盘工具栏点击 **`🌐+ 添加语言`** 按需下载官方 `0.1.3` 插件，或手动安装：
   - 日语 26 键罗马音：`plugin-anthy`
   - 韩语 26 键两套式：`plugin-hangul`
3. 在系统「语言与输入法」中启用 **小企鹅输入法**，并在 App 或 `🌐+` 面板内按需启用 *English*、*拼音*、*Anthy*、*韩文*。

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
3. **自动发版**：推送 `v*` 标签（例如 `git tag v0.1.3-c7 && git push origin v0.1.3-c7`），自动签名构建并发布 GitHub Release（附带 APK 与 `SHA256SUMS.txt`）。

### 3. 本地命令行编译

<details>
<summary>展开查看本地构建环境要求（Ubuntu / Windows MSYS2 / macOS）</summary>

- **JDK**：17 或 21
- **Android SDK & NDK**：Platform / Build-Tools 35–36、CMake `3.31.6`、Android NDK（详见 [`build-logic/convention/src/main/kotlin/Versions.kt`](build-logic/convention/src/main/kotlin/Versions.kt)）
- **系统构建依赖**：`extra-cmake-modules`、`gettext`（提供 `msgfmt`）；若需本地编译 `rime-ice` 词库另需 `libime-bin`（提供 `libime_pinyindict`）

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
