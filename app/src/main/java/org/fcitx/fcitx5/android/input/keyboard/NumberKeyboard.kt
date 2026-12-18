/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import org.fcitx.fcitx5.android.input.popup.PopupAction
import splitties.views.imageResource

@SuppressLint("ViewConstructor")
class NumberKeyboard(
    context: Context,
    theme: Theme,
) : BaseKeyboard(context, theme, Layout) {

    companion object {
        const val Name = "Number"

        val Layout: List<List<KeyDef>> = listOf(
            listOf(
                NumPadKey("+", 0xffab, 23f, 0.16f, KeyDef.Appearance.Variant.Alternative),
                NumPadKey("1", 0xffb1, 28f, 0f),
                NumPadKey("2", 0xffb2, 28f, 0f),
                NumPadKey("3", 0xffb3, 28f, 0f),
                BackspaceKey(0.16f)
            ),
            listOf(
                NumPadKey("-", 0xffad, 23f, 0.16f, KeyDef.Appearance.Variant.Alternative),
                NumPadKey("4", 0xffb4, 28f, 0f),
                NumPadKey("5", 0xffb5, 28f, 0f),
                NumPadKey("6", 0xffb6, 28f, 0f),
                NumPadKey("@", 0x0040, 22f, 0.16f, KeyDef.Appearance.Variant.Alternative)
            ),
            listOf(
                NumPadKey("*", 0xffaa, 23f, 0.16f, KeyDef.Appearance.Variant.Alternative),
                NumPadKey("7", 0xffb7, 28f, 0f),
                NumPadKey("8", 0xffb8, 28f, 0f),
                NumPadKey("9", 0xffb9, 28f, 0f),
                NumPadKey(".", 0xffae, 24f, 0.16f, KeyDef.Appearance.Variant.Alternative)
            ),
            listOf(
                LayoutSwitchKey("返回", TextKeyboard.Name, 0.15f),
                NumPadKey("/", 0xffaf, 22f, 0.11f, KeyDef.Appearance.Variant.Alternative),
                MiniSpaceKey(0.17f),
                NumPadKey("0", 0xffb0, 28f, 0.22f),
                TextPickerSwitchKey("符号", PickerWindow.Key.Symbol, 0.20f, KeyDef.Appearance.Variant.Alternative),
                ReturnKey(0.15f)
            )
        )
    }

    val backspace: ImageKeyView by lazy { findViewById(R.id.button_backspace) }
    val space: ImageKeyView by lazy { findViewById(R.id.button_mini_space) }
    val `return`: ImageKeyView by lazy { findViewById(R.id.button_return) }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        `return`.img.imageResource = returnDrawable
    }

    @SuppressLint("MissingSuperCall")
    override fun onPopupAction(action: PopupAction) {
        // leave empty on purpose to disable popup in NumberKeyboard
    }

}