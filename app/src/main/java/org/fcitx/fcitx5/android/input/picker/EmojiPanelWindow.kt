/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.picker

import android.view.View
import androidx.transition.Transition
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.KeySym
import org.fcitx.fcitx5.android.data.RecentlyUsed
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.keyboard.CommonKeyActionListener
import org.fcitx.fcitx5.android.input.keyboard.KeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyActionListener
import org.fcitx.fcitx5.android.input.keyboard.KeyboardWindow
import org.fcitx.fcitx5.android.input.wm.EssentialWindow
import org.fcitx.fcitx5.android.input.wm.InputWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.mechdancer.dependency.manager.must

class EmojiPanelWindow :
    InputWindow.ExtendedInputWindow<EmojiPanelWindow>(), EssentialWindow {

    override val key: PickerWindow.Key
        get() = PickerWindow.Key.Emoji

    override val showTitle: Boolean = false
    override val title: String = ""

    private val theme by manager.theme()
    private val windowManager: InputWindowManager by manager.must()
    private val commonKeyActionListener: CommonKeyActionListener by manager.must()

    private val emojiPolicy = EmojiPickerPolicy()
    private val emojiRecent by lazy { RecentlyUsed(PickerWindow.Key.Emoji.name, 32) }
    private val kaomojiRecent by lazy { RecentlyUsed(PickerWindow.Key.Emoticon.name, 24) }

    private val emojiCategoryLabels = listOf(
        "笑脸", "人物", "动物", "食物", "旅行", "活动", "物品", "符号", "旗帜"
    )
    private val kaomojiCategoryLabels = listOf(
        "开心", "汗颜", "惊讶", "哭泣", "无语", "卖萌"
    )

    private lateinit var panelLayout: EmojiPanelLayout
    private var currentMode = EmojiPanelLayout.TabMode.Emoji
    private var lastInvalidateKey: Any? = null
    private var cachedEmojiSections: List<EmojiPanelLayout.Section>? = null

    override fun enterAnimation(lastWindow: InputWindow): Transition? = null

    override fun exitAnimation(nextWindow: InputWindow): Transition? = null

    override fun onCreateView(): View {
        panelLayout = EmojiPanelLayout(context, theme).apply {
            onBackClick = {
                windowManager.attachWindow(KeyboardWindow)
            }
            onModeSelected = { mode ->
                currentMode = mode
                reloadSections(scrollToTop = true)
            }
            onEntryClick = { entry ->
                commonKeyActionListener.listener.onKeyAction(
                    KeyAction.CommitAction(entry),
                    KeyActionListener.Source.Keyboard
                )
                if (currentMode == EmojiPanelLayout.TabMode.Emoji) {
                    emojiRecent.insert(entry)
                } else {
                    kaomojiRecent.insert(entry)
                }
            }
            onBackspaceAction = {
                commonKeyActionListener.listener.onKeyAction(
                    KeyAction.SymAction(KeySym(FcitxKeyMapping.FcitxKey_BackSpace)),
                    KeyActionListener.Source.Keyboard
                )
            }
            onSendAction = {
                commonKeyActionListener.listener.onKeyAction(
                    KeyAction.SymAction(KeySym(FcitxKeyMapping.FcitxKey_Return)),
                    KeyActionListener.Source.Keyboard
                )
            }
        }
        return panelLayout
    }

    override fun onCreateBarExtension(): View = panelLayout.createTopBarView()

    private fun buildEmojiBaseSections(): List<EmojiPanelLayout.Section> {
        val invalidateKey = emojiPolicy.invalidateKey()
        if (cachedEmojiSections != null && lastInvalidateKey == invalidateKey) {
            return cachedEmojiSections!!
        }
        lastInvalidateKey = invalidateKey
        val sections = PickerData.Emoji.mapIndexed { index, (_, entries) ->
            val label = emojiCategoryLabels.getOrElse(index) { "分类${index + 1}" }
            val filtered = entries
                .asSequence()
                .filter { emojiPolicy.filter(it) }
                .map { emojiPolicy.transform(it) }
                .toList()
            EmojiPanelLayout.Section(label = label, isRecent = false, items = filtered)
        }
        cachedEmojiSections = sections
        return sections
    }

    private fun buildKaomojiBaseSections(): List<EmojiPanelLayout.Section> {
        return PickerData.Emoticon.mapIndexed { index, (_, entries) ->
            val label = kaomojiCategoryLabels.getOrElse(index) { "分类${index + 1}" }
            EmojiPanelLayout.Section(label = label, isRecent = false, items = entries.toList())
        }
    }

    private fun reloadSections(scrollToTop: Boolean) {
        if (currentMode == EmojiPanelLayout.TabMode.Emoji) {
            val recent = emojiRecent.items
            val all = buildList {
                if (recent.isNotEmpty()) {
                    add(EmojiPanelLayout.Section(label = "最近", isRecent = true, items = recent))
                }
                addAll(buildEmojiBaseSections())
            }
            panelLayout.submitSections(all, columns = 8, scrollToTop = scrollToTop)
        } else {
            val recent = kaomojiRecent.items
            val all = buildList {
                if (recent.isNotEmpty()) {
                    add(EmojiPanelLayout.Section(label = "最近", isRecent = true, items = recent))
                }
                addAll(buildKaomojiBaseSections())
            }
            panelLayout.submitSections(all, columns = 3, scrollToTop = scrollToTop)
        }
    }

    override fun onAttached() {
        currentMode = EmojiPanelLayout.TabMode.Emoji
        panelLayout.setTabMode(EmojiPanelLayout.TabMode.Emoji)
        reloadSections(scrollToTop = true)
    }

    override fun onDetached() {
        // Nothing extra needed
    }
}
