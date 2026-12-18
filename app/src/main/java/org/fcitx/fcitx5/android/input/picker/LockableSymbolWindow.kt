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

class LockableSymbolWindow :
    InputWindow.SimpleInputWindow<LockableSymbolWindow>(), EssentialWindow {

    override val key: PickerWindow.Key
        get() = PickerWindow.Key.Symbol

    private val theme by manager.theme()
    private val windowManager: InputWindowManager by manager.must()
    private val commonKeyActionListener: CommonKeyActionListener by manager.must()

    private val categories = PickerData.SymbolPanelCategories
    private val recentlyUsed by lazy {
        RecentlyUsed(PickerWindow.Key.Symbol.name, 40)
    }

    private lateinit var panelLayout: SymbolPanelLayout
    private var currentCategoryIndex = 1 // Default to 中文
    private var isLocked = false

    override fun enterAnimation(lastWindow: InputWindow): Transition? = null

    override fun exitAnimation(nextWindow: InputWindow): Transition? = null

    override fun onCreateView(): View {
        panelLayout = SymbolPanelLayout(context, theme).apply {
            setCategories(categories)
            onCategorySelected = { index ->
                showCategory(index)
            }
            onSymbolClick = { symbol ->
                commonKeyActionListener.listener.onKeyAction(
                    KeyAction.CommitAction(symbol),
                    KeyActionListener.Source.Keyboard
                )
                recentlyUsed.insert(symbol)
                if (isLocked) {
                    if (categories[currentCategoryIndex].isRecent) {
                        showCategory(currentCategoryIndex, scrollToTop = false)
                    }
                } else {
                    returnToSourceKeyboard()
                }
            }
            onLockClick = {
                isLocked = !isLocked
                setLocked(isLocked)
            }
            onBackspaceAction = {
                commonKeyActionListener.listener.onKeyAction(
                    KeyAction.SymAction(KeySym(FcitxKeyMapping.FcitxKey_BackSpace)),
                    KeyActionListener.Source.Keyboard
                )
            }
            onReturnClick = {
                returnToSourceKeyboard()
            }
        }
        return panelLayout
    }

    private fun showCategory(index: Int, scrollToTop: Boolean = true) {
        val cat = categories.getOrNull(index) ?: return
        currentCategoryIndex = index
        panelLayout.selectCategory(index)
        val items = if (cat.isRecent) recentlyUsed.items else cat.items.toList()
        panelLayout.showSymbols(items, cat.spanCount, scrollToTop)
    }

    private fun returnToSourceKeyboard() {
        (windowManager.getEssentialWindow(KeyboardWindow) as KeyboardWindow).returnFromSymbolPanel()
    }

    override fun onAttached() {
        isLocked = false
        panelLayout.setLocked(false)
        showCategory(1, scrollToTop = true)
    }

    override fun onDetached() {
        isLocked = false
    }
}
