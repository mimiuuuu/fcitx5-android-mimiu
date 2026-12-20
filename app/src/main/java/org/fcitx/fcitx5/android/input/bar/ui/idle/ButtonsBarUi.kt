/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar.ui.idle

import android.content.Context
import android.view.View
import androidx.annotation.DrawableRes
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexboxLayout
import com.google.android.flexbox.JustifyContent
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.input.bar.ui.ToolButton
import splitties.dimensions.dp
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.view

class ButtonsBarUi(override val ctx: Context, private val theme: Theme) : Ui {

    override val root = view(::FlexboxLayout) {
        alignItems = AlignItems.CENTER
        justifyContent = JustifyContent.FLEX_START
        setPadding(ctx.dp(4), 0, ctx.dp(4), 0)
    }

    private fun toolButton(@DrawableRes icon: Int, visible: Boolean = true) = ToolButton(ctx, icon, theme).also {
        val size = ctx.dp(KawaiiBarComponent.HEIGHT)
        it.visibility = if (visible) View.VISIBLE else View.GONE
        root.addView(it, FlexboxLayout.LayoutParams(size, size).apply {
            marginEnd = ctx.dp(2)
        })
    }

    val undoButton = toolButton(R.drawable.ic_baseline_undo_24, visible = false).apply {
        contentDescription = ctx.getString(R.string.undo)
    }

    val redoButton = toolButton(R.drawable.ic_baseline_redo_24, visible = false).apply {
        contentDescription = ctx.getString(R.string.redo)
    }

    val cursorMoveButton = toolButton(R.drawable.ic_cursor_move, visible = false).apply {
        contentDescription = ctx.getString(R.string.text_editing)
    }

    val clipboardButton = toolButton(R.drawable.ic_clipboard).apply {
        contentDescription = ctx.getString(R.string.clipboard)
    }

    val emojiButton = toolButton(R.drawable.ic_baseline_tag_faces_24).apply {
        contentDescription = ctx.getString(R.string.emoji_panel)
    }

    val heightResizeButton = toolButton(R.drawable.ic_height_resize).apply {
        contentDescription = ctx.getString(R.string.adjust_keyboard_height)
    }

    val widthResizeButton = toolButton(R.drawable.ic_width_shrink).apply {
        contentDescription = ctx.getString(R.string.adjust_keyboard_width)
    }

    val addLanguageButton = toolButton(R.drawable.ic_add_language).apply {
        contentDescription = ctx.getString(R.string.add_language)
    }

    val moreButton = toolButton(R.drawable.ic_baseline_more_horiz_24, visible = false).apply {
        contentDescription = ctx.getString(R.string.status_area)
    }

}
