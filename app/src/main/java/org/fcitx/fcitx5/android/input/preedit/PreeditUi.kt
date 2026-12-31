/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.preedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Paint
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
import android.text.Spanned
import android.text.SpannedString
import android.text.style.DynamicDrawableSpan
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.text.buildSpannedString
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.data.theme.Theme
import splitties.dimensions.dp
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.textView
import splitties.views.dsl.core.verticalLayout
import kotlin.math.abs

open class PreeditUi(
    override val ctx: Context,
    private val theme: Theme,
    private val setupTextView: (TextView.() -> Unit)? = null
) : Ui {

    var onCursorTap: ((charOffset: Int) -> Unit)? = null

    private var lastPreeditText: String = ""
    private var lastAuxUpLength: Int = 0
    private var lastUpCursor: Int = -1
    private var hasCursorSpan: Boolean = false

    class CursorSpan(ctx: Context, @ColorInt color: Int, metrics: Paint.FontMetricsInt) :
        DynamicDrawableSpan() {
        private val drawable = ShapeDrawable(RectShape()).apply {
            paint.color = color
            setBounds(0, metrics.ascent, ctx.dp(1.5f).toInt().coerceAtLeast(2), metrics.bottom)
        }

        override fun getDrawable() = drawable
    }

    private val cursorSpan by lazy {
        CursorSpan(ctx, theme.accentKeyBackgroundColor, upView.paint.fontMetricsInt)
    }

    private val touchSlop = ViewConfiguration.get(ctx).scaledTouchSlop

    private fun createTextView() = textView {
        setTextColor(theme.keyTextColor)
        textSize = 16f
        isClickable = true
        isLongClickable = true
        setOnLongClickListener { true }
        setupTextView?.invoke(this)
    }

    @SuppressLint("ClickableViewAccessibility")
    private val upView = createTextView().apply {
        if (paddingTop == 0 && paddingBottom == 0) {
            setPadding(paddingLeft, ctx.dp(5), paddingRight, ctx.dp(5))
        }
        var downX = 0f
        var downY = 0f
        setOnTouchListener { v, event ->
            val tv = v as TextView
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val moved = abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop
                    if (!moved && lastPreeditText.isNotEmpty() && tv.layout != null) {
                        val visualOffset = tv.getOffsetForPosition(event.x, event.y)
                        if (visualOffset >= 0) {
                            val adjustedVisual = if (hasCursorSpan && visualOffset > lastUpCursor) {
                                visualOffset - 1
                            } else {
                                visualOffset
                            }
                            val charOffset = (adjustedVisual - lastAuxUpLength).coerceIn(0, lastPreeditText.length)
                            onCursorTap?.invoke(charOffset)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_MOVE, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
    }

    private val downView = createTextView()

    val touchTargets: List<View> by lazy { listOf(upView, downView) }

    var visible = false
        private set

    override val root: View = verticalLayout {
        add(upView, lParams())
        add(downView, lParams())
    }

    private fun updateTextView(view: TextView, str: CharSequence, visible: Boolean) {
        view.text = str
        view.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun update(inputPanel: FcitxEvent.InputPanelEvent.Data) {
        val activeBkg = theme.genericActiveBackgroundColor
        val preeditSpan = inputPanel.preedit.toSpannedString(activeBkg)
        lastPreeditText = preeditSpan.toString()
        val upString: SpannedString
        val upCursor: Int
        if (inputPanel.auxUp.isEmpty()) {
            lastAuxUpLength = 0
            upString = preeditSpan
            upCursor = inputPanel.preedit.cursor
        } else {
            val auxUpSpan = inputPanel.auxUp.toSpannedString(activeBkg)
            lastAuxUpLength = auxUpSpan.length
            upString = buildSpannedString {
                append(auxUpSpan)
                append(preeditSpan)
            }
            upCursor = inputPanel.preedit.cursor.let {
                if (it < 0) it
                else auxUpSpan.length + it
            }
        }
        lastUpCursor = upCursor
        val downString = inputPanel.auxDown.toSpannedString(activeBkg)
        val hasUp = upString.isNotEmpty()
        val hasDown = downString.isNotEmpty()
        visible = hasUp || hasDown
        if (!visible) {
            hasCursorSpan = false
            updateTextView(upView, "", false)
            updateTextView(downView, "", false)
            return
        }
        hasCursorSpan = upCursor in 0 until upString.length
        val upStringWithCursor = if (!hasCursorSpan) {
            upString
        } else buildSpannedString {
            if (upCursor > 0) append(upString, 0, upCursor)
            append('|')
            setSpan(cursorSpan, upCursor, upCursor + 1, Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
            append(upString, upCursor, upString.length)
        }
        updateTextView(upView, upStringWithCursor, hasUp)
        updateTextView(downView, downString, hasDown)
    }
}
