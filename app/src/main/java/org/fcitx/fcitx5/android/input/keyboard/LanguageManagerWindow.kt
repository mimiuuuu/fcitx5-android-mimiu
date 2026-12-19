/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.data.DataManager
import org.fcitx.fcitx5.android.daemon.FcitxDaemon
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.utils.AppUtil
import org.fcitx.fcitx5.android.utils.alpha
import org.fcitx.fcitx5.android.utils.pressHighlightDrawable
import splitties.dimensions.dp
import splitties.views.backgroundColor

class LanguageManagerWindow : InputWindow.ExtendedInputWindow<LanguageManagerWindow>() {

    override val title: String by lazy {
        context.getString(R.string.language_manager_title)
    }

    override val showTitle: Boolean = true

    private val theme by manager.theme()
    private val fcitx by manager.fcitx()

    private data class LangPluginSpec(
        val displayTitle: String,
        val imUniqueName: String,
        val pluginSuffix: String,
        val downloadUrl: String
    )

    private val specs = listOf(
        LangPluginSpec(
            displayTitle = "日语 · 26 键罗马音（Anthy）",
            imUniqueName = "anthy",
            pluginSuffix = ".plugin.anthy",
            downloadUrl = "https://github.com/fcitx5-android/fcitx5-android/releases/download/0.1.3/org.fcitx.fcitx5.android.plugin.anthy-0.1.3-0-g048f581c-arm64-v8a-release.apk"
        ),
        LangPluginSpec(
            displayTitle = "韩语 · 26 键两套式（Hangul）",
            imUniqueName = "hangul",
            pluginSuffix = ".plugin.hangul",
            downloadUrl = "https://github.com/fcitx5-android/fcitx5-android/releases/download/0.1.3/org.fcitx.fcitx5.android.plugin.hangul-0.1.3-0-g048f581c-arm64-v8a-release.apk"
        )
    )

    private data class CardRefs(
        val spec: LangPluginSpec,
        val subtitle: TextView,
        val actionButton: TextView
    )

    private val cardRefsList = mutableListOf<CardRefs>()
    private lateinit var rootScroll: ScrollView

    override fun onCreateView(): View {
        cardRefsList.clear()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(12), context.dp(8), context.dp(12), context.dp(8))
        }

        container.addView(
            TextView(context).apply {
                text = "日韩语言插件（按需拉取 · 兼容官方 0.1.3）"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(theme.altKeyTextColor)
                setPadding(context.dp(2), 0, 0, context.dp(6))
            }
        )

        specs.forEach { spec ->
            val refs = buildPluginCard(spec)
            cardRefsList.add(refs)
            container.addView(
                refs.rootView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = context.dp(6)
                }
            )
        }

        container.addView(
            TextView(context).apply {
                text = "快捷入口"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(theme.altKeyTextColor)
                setPadding(context.dp(2), context.dp(2), 0, context.dp(6))
            }
        )

        val quickRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(
                makeQuickButton("管理输入法") {
                    AppUtil.launchMainToInputMethodList(context)
                },
                LinearLayout.LayoutParams(0, context.dp(34), 1f).apply {
                    marginEnd = context.dp(6)
                }
            )
            addView(
                makeQuickButton("插件列表") {
                    AppUtil.launchMainToPlugins(context)
                },
                LinearLayout.LayoutParams(0, context.dp(34), 1f).apply {
                    marginEnd = context.dp(6)
                }
            )
            addView(
                makeQuickButton("更多 0.1.3 插件") {
                    openUrl("https://github.com/fcitx5-android/fcitx5-android/releases/tag/0.1.3")
                },
                LinearLayout.LayoutParams(0, context.dp(34), 1.15f)
            )
        }
        container.addView(quickRow)

        rootScroll = ScrollView(context).apply {
            backgroundColor = theme.backgroundColor
            isVerticalScrollBarEnabled = false
            addView(
                container,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        return rootScroll
    }

    private data class BuiltCard(
        val rootView: View,
        val subtitle: TextView,
        val actionButton: TextView
    )

    private fun buildPluginCard(spec: LangPluginSpec): CardRefs {
        val built = createCardLayout(spec)
        return CardRefs(spec, built.subtitle, built.actionButton)
    }

    private val CardRefs.rootView: View
        get() = subtitle.parent.parent as View

    private fun createCardLayout(spec: LangPluginSpec): BuiltCard {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(context.dp(12), context.dp(9), context.dp(12), context.dp(9))
            background = GradientDrawable().apply {
                cornerRadius = context.dp(10f)
                setColor(theme.keyBackgroundColor)
                setStroke(context.dp(1), theme.dividerColor.alpha(0.55f))
            }
        }

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val titleTv = TextView(context).apply {
            text = spec.displayTitle
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
            setTextColor(theme.keyTextColor)
            setTypeface(null, Typeface.BOLD)
        }
        val subtitleTv = TextView(context).apply {
            text = "正在检测状态…"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(theme.altKeyTextColor)
            setPadding(0, context.dp(3), 0, 0)
        }
        textCol.addView(titleTv)
        textCol.addView(subtitleTv)

        val actionBtn = TextView(context).apply {
            text = "…"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            minWidth = context.dp(78)
            setPadding(context.dp(12), context.dp(7), context.dp(12), context.dp(7))
            foreground = pressHighlightDrawable(theme.keyPressHighlightColor)
        }

        card.addView(
            textCol,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = context.dp(10)
            }
        )
        card.addView(
            actionBtn,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        return BuiltCard(card, subtitleTv, actionBtn)
    }

    private fun makeQuickButton(label: String, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(theme.keyTextColor)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = context.dp(8f)
                setColor(theme.altKeyBackgroundColor)
                setStroke(context.dp(1), theme.dividerColor.alpha(0.45f))
            }
            foreground = pressHighlightDrawable(theme.keyPressHighlightColor)
            setOnClickListener { onClick() }
        }
    }

    private fun styleButton(btn: TextView, label: String, primary: Boolean, onClick: () -> Unit) {
        btn.text = label
        btn.setTextColor(if (primary) theme.accentKeyTextColor else theme.keyTextColor)
        btn.background = GradientDrawable().apply {
            cornerRadius = context.dp(8f)
            setColor(if (primary) theme.accentKeyBackgroundColor else theme.altKeyBackgroundColor)
        }
        btn.setOnClickListener { onClick() }
    }

    private fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            Toast.makeText(context, "未找到可用的浏览器应用", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshStates() {
        val detected = DataManager.detectPlugins().loaded
        val synced = DataManager.getSyncedPluginSet().loaded

        fcitx.launchOnReady { api ->
            val enabled = api.enabledIme().map { it.uniqueName }.toMutableList()
            val available = api.availableIme().map { it.uniqueName }.toSet()

            if (!::rootScroll.isInitialized) return@launchOnReady
            rootScroll.post {
                cardRefsList.forEach { refs ->
                    val spec = refs.spec
                    val isDetected = detected.any {
                        it.packageName.endsWith(spec.pluginSuffix) || it.name.equals(spec.imUniqueName, ignoreCase = true)
                    }
                    val isSynced = synced.any {
                        it.packageName.endsWith(spec.pluginSuffix) || it.name.equals(spec.imUniqueName, ignoreCase = true)
                    } || available.contains(spec.imUniqueName)
                    val isEnabled = enabled.contains(spec.imUniqueName)

                    when {
                        !isDetected && !isSynced -> {
                            refs.subtitle.text = "未安装 · 点击跳转下载官方 0.1.3 插件"
                            styleButton(refs.actionButton, "拉取下载", primary = true) {
                                openUrl(spec.downloadUrl)
                            }
                        }
                        isDetected && !isSynced -> {
                            refs.subtitle.text = "已安装 · 需要重载生效"
                            styleButton(refs.actionButton, "重载生效", primary = true) {
                                refs.subtitle.text = "正在重载引擎…"
                                DataManager.addOnNextSyncedCallback {
                                    rootScroll.post { refreshStates() }
                                }
                                FcitxDaemon.restartFcitx()
                            }
                        }
                        isSynced && !isEnabled -> {
                            refs.subtitle.text = "插件已加载 · 可直接启用"
                            styleButton(refs.actionButton, "一键启用", primary = true) {
                                toggleIme(spec.imUniqueName, enable = true)
                            }
                        }
                        else -> {
                            refs.subtitle.text = "已启用 · 空格左右滑即可切换"
                            styleButton(refs.actionButton, "已启用 ✓", primary = false) {
                                toggleIme(spec.imUniqueName, enable = false)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun toggleIme(uniqueName: String, enable: Boolean) {
        fcitx.launchOnReady { api ->
            val current = api.enabledIme().map { it.uniqueName }.toMutableList()
            if (enable) {
                if (!current.contains(uniqueName)) {
                    current.add(uniqueName)
                    api.setEnabledIme(current.toTypedArray())
                }
            } else {
                if (current.size <= 1) {
                    rootScroll.post {
                        Toast.makeText(context, "至少保留一个已启用的输入法", Toast.LENGTH_SHORT).show()
                    }
                    return@launchOnReady
                }
                if (current.remove(uniqueName)) {
                    api.setEnabledIme(current.toTypedArray())
                }
            }
            rootScroll.post { refreshStates() }
        }
    }

    override fun onAttached() {
        refreshStates()
    }

    override fun onDetached() {
        // Nothing extra needed
    }
}
