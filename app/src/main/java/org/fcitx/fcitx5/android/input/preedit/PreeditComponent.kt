/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.preedit

import android.view.View
import org.fcitx.fcitx5.android.core.FcitxAPI
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.core.KeySym
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.dependency.context
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.theme
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.horizontalPadding

class PreeditComponent : UniqueComponent<PreeditComponent>(), Dependent, InputBroadcastReceiver,
    ManagedHandler by managedHandler() {

    private val context by manager.context()
    private val theme by manager.theme()
    private val fcitx by manager.fcitx()

    val ui by lazy {
        val keyBorder = ThemeManager.prefs.keyBorder.getValue()
        val bkgColor =
            if (!keyBorder && theme is Theme.Builtin) theme.barColor else theme.backgroundColor
        PreeditUi(context, theme, setupTextView = {
            backgroundColor = bkgColor
            horizontalPadding = dp(8)
        }).apply {
            onCursorTap = { targetCharOffset ->
                fcitx.launchOnReady { fcitxApi ->
                    movePreeditCursor(fcitxApi, targetCharOffset)
                }
            }
            // TODO make it customizable
            root.alpha = 0.92f
            root.visibility = View.GONE
        }
    }

    override fun onInputPanelUpdate(data: FcitxEvent.InputPanelEvent.Data) {
        ui.update(data)
        ui.root.visibility = if (ui.visible) View.VISIBLE else View.GONE
    }

    /**
     * Move cursor inside floating preedit using directional keys rather than
     * [FcitxAPI.moveCursor], because PinyinEngine's LeftClick InvokeAction requires
     * CapabilityFlag::Preedit (clientPreedit) and otherwise falls back to resetting preedit.
     */
    private suspend fun movePreeditCursor(fcitxApi: FcitxAPI, targetCharOffset: Int) {
        val initial = fcitxApi.inputPanelCached.preedit
        if (initial.isEmpty() || initial.cursor < 0) return
        val clampedTarget = targetCharOffset.coerceIn(0, initial.length)
        var cur = initial.cursor
        if (cur == clampedTarget) return

        if (clampedTarget >= initial.length) {
            fcitxApi.sendKey(KeySym(FcitxKeyMapping.FcitxKey_End), KeyStates.Virtual)
            return
        }

        val goingLeft = clampedTarget < cur
        val key = KeySym(
            if (goingLeft) FcitxKeyMapping.FcitxKey_Left else FcitxKeyMapping.FcitxKey_Right
        )
        val maxSteps = (initial.length + 4).coerceAtMost(128)
        var prevLen = initial.length
        for (step in 0 until maxSteps) {
            val prevCursor = cur
            fcitxApi.sendKey(key, KeyStates.Virtual)
            val after = fcitxApi.inputPanelCached.preedit
            if (after.isEmpty() || after.cursor < 0) break
            cur = after.cursor
            if (cur == prevCursor && after.length == prevLen) break
            // Stop when cancelling a selected Chinese phrase expands it back to raw pinyin
            if (goingLeft && after.length - prevLen >= 3) break
            prevLen = after.length
            if (goingLeft) {
                if (cur <= clampedTarget) {
                    if (cur < clampedTarget && prevCursor - clampedTarget <= clampedTarget - cur) {
                        fcitxApi.sendKey(KeySym(FcitxKeyMapping.FcitxKey_Right), KeyStates.Virtual)
                    }
                    break
                }
            } else {
                if (cur >= clampedTarget) {
                    if (cur > clampedTarget && clampedTarget - prevCursor <= cur - clampedTarget) {
                        fcitxApi.sendKey(KeySym(FcitxKeyMapping.FcitxKey_Left), KeyStates.Virtual)
                    }
                    break
                }
            }
        }
    }
}
