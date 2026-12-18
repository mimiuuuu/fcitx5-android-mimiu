/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.utils.alpha
import org.fcitx.fcitx5.android.utils.pressHighlightDrawable
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.constraintlayout.centerInParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.leftOfParent
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.constraintlayout.rightOfParent
import splitties.views.dsl.constraintlayout.topOfParent
import splitties.views.dsl.core.add
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.wrapContent
import kotlin.math.roundToInt

@SuppressLint("ViewConstructor")
class KeyboardHeightOverlay(
    context: Context,
    private val theme: Theme,
    private val baseHeightPxProvider: () -> Int
) : ConstraintLayout(context) {

    private val keyboardPrefs = AppPrefs.getInstance().keyboard

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun activePref(): ManagedPreference.PInt =
        if (isLandscape()) keyboardPrefs.keyboardHeightPercentLandscape
        else keyboardPrefs.keyboardHeightPercent

    private fun minPercent(): Int = if (isLandscape()) 30 else 20
    private fun maxPercent(): Int = if (isLandscape()) 70 else 55
    private fun defaultPercent(): Int = if (isLandscape()) 49 else 30

    private fun applyPercent(percent: Int) {
        val clamped = percent.coerceIn(minPercent(), maxPercent())
        val pref = activePref()
        if (pref.getValue() != clamped) {
            pref.setValue(clamped)
        }
        updateReadout(clamped)
    }

    private fun updateReadout(percent: Int = activePref().getValue()) {
        percentText.text = "键盘高度  $percent%"
    }

    private var dragStartRawY = 0f
    private var dragStartPercent = 30

    private val topAccentLine = View(context).apply {
        backgroundColor = theme.accentKeyBackgroundColor
    }

    private val dragPill = View(context).apply {
        background = GradientDrawable().apply {
            cornerRadius = dp(2f)
            setColor(theme.accentKeyBackgroundColor)
        }
    }

    private val dragHint = TextView(context).apply {
        text = "↕ 上下拖动调整高度"
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
        setTextColor(theme.keyTextColor)
        setTypeface(null, Typeface.BOLD)
    }

    private val topDragBar = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        backgroundColor = theme.barColor
        addView(topAccentLine, LinearLayout.LayoutParams(matchParent, dp(3)))
        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(dragPill, LinearLayout.LayoutParams(dp(28), dp(4)).apply {
                marginEnd = dp(8)
            })
            addView(dragHint, LinearLayout.LayoutParams(wrapContent, wrapContent))
        }
        addView(inner, LinearLayout.LayoutParams(matchParent, 0, 1f))

        setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartRawY = event.rawY
                    dragStartPercent = activePref().getValue()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val basePx = baseHeightPxProvider().coerceAtLeast(1)
                    val deltaUpPx = dragStartRawY - event.rawY
                    val deltaPct = (deltaUpPx * 100f / basePx).roundToInt()
                    applyPercent(dragStartPercent + deltaPct)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
    }

    private val percentText = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
        setTextColor(theme.popupTextColor)
        setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER
    }

    private fun makeActionButton(
        label: String,
        bgColor: Int,
        fgColor: Int,
        widthDp: Int = 58,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
        setTextColor(fgColor)
        setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            cornerRadius = dp(8f)
            setColor(bgColor)
        }
        foreground = pressHighlightDrawable(theme.keyPressHighlightColor)
        layoutParams = LinearLayout.LayoutParams(dp(widthDp), dp(36))
        setOnClickListener { onClick() }
    }

    private val controlCard = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(16), dp(12), dp(16), dp(12))
        elevation = dp(6f)
        background = GradientDrawable().apply {
            cornerRadius = dp(14f)
            setColor(theme.popupBackgroundColor)
            setStroke(dp(1), theme.dividerColor.alpha(0.6f))
        }

        addView(percentText, LinearLayout.LayoutParams(wrapContent, wrapContent).apply {
            bottomMargin = dp(10)
        })

        val buttonRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                makeActionButton("−", theme.altKeyBackgroundColor, theme.keyTextColor, 56) {
                    applyPercent(activePref().getValue() - 1)
                }.also {
                    (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(8)
                }
            )
            addView(
                makeActionButton("重置", theme.altKeyBackgroundColor, theme.keyTextColor, 68) {
                    applyPercent(defaultPercent())
                }.also {
                    (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(8)
                }
            )
            addView(
                makeActionButton("+", theme.altKeyBackgroundColor, theme.keyTextColor, 56) {
                    applyPercent(activePref().getValue() + 1)
                }
            )
        }
        addView(buttonRow, LinearLayout.LayoutParams(wrapContent, wrapContent).apply {
            bottomMargin = dp(10)
        })

        addView(
            TextView(context).apply {
                text = "完成"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
                setTextColor(theme.accentKeyTextColor)
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = dp(8f)
                    setColor(theme.accentKeyBackgroundColor)
                }
                foreground = pressHighlightDrawable(theme.keyPressHighlightColor)
                setOnClickListener { hide() }
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36))
        )
    }

    init {
        visibility = GONE
        isClickable = true
        isFocusable = true
        backgroundColor = if (theme.isDark) 0x58000000 else 0x36000000

        add(topDragBar, lParams(matchConstraints, dp(KawaiiBarComponent.HEIGHT)) {
            topOfParent()
            leftOfParent()
            rightOfParent()
        })
        add(controlCard, lParams(wrapContent, wrapContent) {
            centerInParent()
        })
    }

    fun show() {
        updateReadout()
        visibility = VISIBLE
    }

    fun hide() {
        visibility = GONE
    }
}
