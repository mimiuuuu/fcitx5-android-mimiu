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
import androidx.core.view.updateLayoutParams
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.utils.alpha
import org.fcitx.fcitx5.android.utils.pressHighlightDrawable
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.constraintlayout.below
import splitties.views.dsl.constraintlayout.bottomOfParent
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
class KeyboardWidthOverlay(
    context: Context,
    private val theme: Theme
) : ConstraintLayout(context) {

    private val keyboardPrefs = AppPrefs.getInstance().keyboard

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun activePref(): ManagedPreference.PInt =
        if (isLandscape()) keyboardPrefs.textKeyboardSidePaddingLandscape
        else keyboardPrefs.textKeyboardSidePadding

    private fun minDp(): Int = 0
    private fun maxDp(): Int = if (isLandscape()) 160 else 80
    private fun presetsDp(): IntArray =
        if (isLandscape()) intArrayOf(0, 32, 64, 96) else intArrayOf(0, 12, 24, 36)

    private var dragStartRawX = 0f
    private var dragStartDp = 0
    private var dragDirection = 1f

    private val topAccentLine = View(context).apply {
        backgroundColor = theme.accentKeyBackgroundColor
    }

    private val leftGuideLine = View(context).apply {
        backgroundColor = theme.accentKeyBackgroundColor
    }

    private val rightGuideLine = View(context).apply {
        backgroundColor = theme.accentKeyBackgroundColor
    }

    private val dragPill = View(context).apply {
        background = GradientDrawable().apply {
            cornerRadius = dp(2f)
            setColor(theme.accentKeyBackgroundColor)
        }
    }

    private val dragHint = TextView(context).apply {
        text = "↔ 向内拖动调整 26 键内缩"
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

        setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartRawX = event.rawX
                    dragStartDp = activePref().getValue()
                    // Dragging inward toward the center increases shrink on either side
                    dragDirection = if (event.x <= v.width / 2f) 1f else -1f
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val density = resources.displayMetrics.density.coerceAtLeast(1f)
                    val deltaInwardDp = ((event.rawX - dragStartRawX) * dragDirection / density).roundToInt()
                    applyPaddingDp(dragStartDp + deltaInwardDp)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
    }

    private val readoutText = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
        setTextColor(theme.popupTextColor)
        setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER
    }

    private val presetButtons = mutableListOf<TextView>()

    private fun makeActionButton(
        label: String,
        bgColor: Int,
        fgColor: Int,
        widthDp: Int = 58,
        heightDp: Int = 36,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
        setTextColor(fgColor)
        setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            cornerRadius = dp(8f)
            setColor(bgColor)
        }
        foreground = pressHighlightDrawable(theme.keyPressHighlightColor)
        layoutParams = LinearLayout.LayoutParams(dp(widthDp), dp(heightDp))
        setOnClickListener { onClick() }
    }

    private val presetRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun rebuildPresets(currentDp: Int) {
        presetRow.removeAllViews()
        presetButtons.clear()
        val presets = presetsDp()
        presets.forEachIndexed { index, value ->
            val selected = currentDp == value
            val label = if (value == 0) "关闭" else "${value}dp"
            val btn = makeActionButton(
                label = label,
                bgColor = if (selected) theme.accentKeyBackgroundColor else theme.altKeyBackgroundColor,
                fgColor = if (selected) theme.accentKeyTextColor else theme.keyTextColor,
                widthDp = 48,
                heightDp = 32
            ) {
                applyPaddingDp(value)
            }.also {
                if (index < presets.lastIndex) {
                    (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(6)
                }
            }
            presetButtons.add(btn)
            presetRow.addView(btn)
        }
    }

    private fun applyPaddingDp(paddingDp: Int) {
        val clamped = paddingDp.coerceIn(minDp(), maxDp())
        val pref = activePref()
        if (pref.getValue() != clamped) {
            pref.setValue(clamped)
        }
        updateReadout(clamped)
    }

    private fun updateReadout(paddingDp: Int = activePref().getValue()) {
        readoutText.text = if (paddingDp == 0) {
            "26 键左右内缩  关闭"
        } else {
            "26 键左右内缩  $paddingDp dp"
        }
        val px = dp(paddingDp)
        leftGuideLine.visibility = if (paddingDp > 0) VISIBLE else GONE
        rightGuideLine.visibility = if (paddingDp > 0) VISIBLE else GONE
        leftGuideLine.updateLayoutParams<LayoutParams> {
            leftMargin = px
        }
        rightGuideLine.updateLayoutParams<LayoutParams> {
            rightMargin = px
        }
        rebuildPresets(paddingDp)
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

        addView(readoutText, LinearLayout.LayoutParams(wrapContent, wrapContent).apply {
            bottomMargin = dp(8)
        })

        addView(presetRow, LinearLayout.LayoutParams(wrapContent, wrapContent).apply {
            bottomMargin = dp(8)
        })

        val buttonRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                makeActionButton("−", theme.altKeyBackgroundColor, theme.keyTextColor, 56) {
                    applyPaddingDp(activePref().getValue() - 2)
                }.also {
                    (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(8)
                }
            )
            addView(
                makeActionButton("重置", theme.altKeyBackgroundColor, theme.keyTextColor, 68) {
                    applyPaddingDp(0)
                }.also {
                    (it.layoutParams as LinearLayout.LayoutParams).marginEnd = dp(8)
                }
            )
            addView(
                makeActionButton("+", theme.altKeyBackgroundColor, theme.keyTextColor, 56) {
                    applyPaddingDp(activePref().getValue() + 2)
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
        add(leftGuideLine, lParams(dp(2), matchConstraints) {
            below(topDragBar)
            bottomOfParent()
            leftOfParent()
        })
        add(rightGuideLine, lParams(dp(2), matchConstraints) {
            below(topDragBar)
            bottomOfParent()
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
