/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.picker

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.AutoScaleTextView
import org.fcitx.fcitx5.android.input.keyboard.CustomGestureView
import org.fcitx.fcitx5.android.utils.alpha
import org.fcitx.fcitx5.android.utils.pressHighlightDrawable
import org.fcitx.fcitx5.android.utils.rippleDrawable
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.constraintlayout.above
import splitties.views.dsl.constraintlayout.bottomOfParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.leftOfParent
import splitties.views.dsl.constraintlayout.leftToRightOf
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.constraintlayout.rightOfParent
import splitties.views.dsl.constraintlayout.topOfParent
import splitties.views.dsl.core.add
import splitties.views.dsl.core.matchParent
import splitties.views.gravityCenter
import splitties.views.imageResource

@SuppressLint("ViewConstructor")
class SymbolPanelLayout(
    context: Context,
    private val theme: Theme
) : ConstraintLayout(context) {

    var onCategorySelected: ((Int) -> Unit)? = null
    var onSymbolClick: ((String) -> Unit)? = null
    var onLockClick: (() -> Unit)? = null
    var onBackspaceAction: (() -> Unit)? = null
    var onReturnClick: (() -> Unit)? = null

    private val keyRipple by ThemeManager.prefs.keyRippleEffect

    private data class SidebarTabHolder(
        val container: FrameLayout,
        val indicator: View,
        val label: TextView
    )

    private val sidebarTabs = mutableListOf<SidebarTabHolder>()
    private var selectedCategoryIndex = -1

    private fun pressFeedbackDrawable() =
        if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
        else pressHighlightDrawable(theme.keyPressHighlightColor)

    private fun roundedKeyBg(color: Int, radiusDp: Float = 8f, strokeAlpha: Float = 0.22f) =
        GradientDrawable().apply {
            cornerRadius = dp(radiusDp)
            setColor(color)
            if (strokeAlpha > 0f) {
                setStroke(dp(1), theme.dividerColor.alpha(strokeAlpha))
            }
        }

    private val sidebarList = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(6), dp(6), dp(4), dp(6))
    }

    private val sidebarScroll = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        backgroundColor = theme.backgroundColor
        addView(
            sidebarList,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private val gridLayoutManager = GridLayoutManager(context, 4)
    private val gridAdapter = SymbolGridAdapter()

    val recyclerView = RecyclerView(context).apply {
        layoutManager = gridLayoutManager
        adapter = gridAdapter
        backgroundColor = theme.backgroundColor
        clipToPadding = false
        setPadding(dp(3), dp(5), dp(5), dp(5))
        overScrollMode = View.OVER_SCROLL_NEVER
        itemAnimator = null
    }

    private val emptyHint = TextView(context).apply {
        text = "暂无最近使用的符号"
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
        setTextColor(theme.altKeyTextColor.alpha(0.55f))
        gravity = Gravity.CENTER
        visibility = View.GONE
    }

    private val gridContainer = FrameLayout(context).apply {
        backgroundColor = theme.backgroundColor
        addView(recyclerView, FrameLayout.LayoutParams(matchParent, matchParent))
        addView(emptyHint, FrameLayout.LayoutParams(matchParent, matchParent, Gravity.CENTER))
    }

    private val lockIcon = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        imageResource = R.drawable.ic_lock_open
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
    }

    private val lockButton = FrameLayout(context).apply {
        val iconSize = dp(20)
        addView(
            lockIcon,
            FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
        )
        background = roundedKeyBg(theme.altKeyBackgroundColor, 8f, 0.16f)
        outlineProvider = ViewOutlineProvider.BACKGROUND
        clipToOutline = true
        foreground = pressFeedbackDrawable()
        contentDescription = context.getString(R.string.symbol_panel_lock)
        setOnClickListener { onLockClick?.invoke() }
    }

    private fun makeBottomIconButton(
        iconRes: Int,
        onClick: () -> Unit
    ): FrameLayout {
        val icon = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            imageResource = iconRes
            imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
        }
        return FrameLayout(context).apply {
            addView(icon, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
            background = roundedKeyBg(theme.altKeyBackgroundColor, 8f, 0.16f)
            outlineProvider = ViewOutlineProvider.BACKGROUND
            clipToOutline = true
            foreground = pressFeedbackDrawable()
            setOnClickListener { onClick() }
        }
    }

    private val pageUpButton = makeBottomIconButton(R.drawable.ic_baseline_expand_less_24) {
        scrollPage(-1)
    }

    private val pageDownButton = makeBottomIconButton(R.drawable.ic_baseline_expand_more_24) {
        scrollPage(1)
    }

    private val backspaceIcon = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        imageResource = R.drawable.ic_baseline_backspace_24
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
    }

    private val backspaceButton = CustomGestureView(context).apply {
        val iconSize = dp(20)
        addView(
            backspaceIcon,
            FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
        )
        background = roundedKeyBg(theme.altKeyBackgroundColor, 8f, 0.16f)
        outlineProvider = ViewOutlineProvider.BACKGROUND
        clipToOutline = true
        foreground = pressFeedbackDrawable()
        repeatEnabled = true
        onRepeatListener = { onBackspaceAction?.invoke() }
        setOnClickListener { onBackspaceAction?.invoke() }
    }

    private val returnButton = TextView(context).apply {
        text = context.getString(R.string.symbol_panel_return)
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        setTextColor(theme.accentKeyTextColor)
        background = roundedKeyBg(theme.accentKeyBackgroundColor, 8f, 0f)
        outlineProvider = ViewOutlineProvider.BACKGROUND
        clipToOutline = true
        foreground = pressFeedbackDrawable()
        setOnClickListener { onReturnClick?.invoke() }
    }

    private val bottomBar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        backgroundColor = theme.backgroundColor
        setPadding(dp(6), dp(3), dp(6), dp(6))
        addView(lockButton, LinearLayout.LayoutParams(0, matchParent, 1f).apply {
            marginEnd = dp(5)
        })
        addView(pageUpButton, LinearLayout.LayoutParams(0, matchParent, 1f).apply {
            marginEnd = dp(5)
        })
        addView(pageDownButton, LinearLayout.LayoutParams(0, matchParent, 1f).apply {
            marginEnd = dp(5)
        })
        addView(backspaceButton, LinearLayout.LayoutParams(0, matchParent, 1f).apply {
            marginEnd = dp(5)
        })
        addView(returnButton, LinearLayout.LayoutParams(0, matchParent, 1.35f))
    }

    init {
        backgroundColor = theme.backgroundColor

        add(sidebarScroll, lParams(dp(70), matchConstraints) {
            leftOfParent()
            topOfParent()
            above(bottomBar)
        })
        add(gridContainer, lParams(matchConstraints, matchConstraints) {
            leftToRightOf(sidebarScroll)
            rightOfParent()
            topOfParent()
            above(bottomBar)
        })
        add(bottomBar, lParams(matchConstraints, dp(50)) {
            leftOfParent()
            rightOfParent()
            bottomOfParent()
        })
    }

    fun setCategories(categories: List<PickerData.SymbolCategory>) {
        sidebarList.removeAllViews()
        sidebarTabs.clear()
        selectedCategoryIndex = -1
        categories.forEachIndexed { index, category ->
            val indicator = View(context).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(2f)
                    setColor(theme.accentKeyBackgroundColor)
                }
                visibility = View.INVISIBLE
            }
            val label = TextView(context).apply {
                text = category.label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(theme.altKeyTextColor.alpha(0.82f))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val container = FrameLayout(context).apply {
                outlineProvider = ViewOutlineProvider.BACKGROUND
                clipToOutline = true
                foreground = pressFeedbackDrawable()
                addView(
                    indicator,
                    FrameLayout.LayoutParams(dp(3), dp(16), Gravity.START or Gravity.CENTER_VERTICAL).apply {
                        marginStart = dp(4)
                    }
                )
                addView(
                    label,
                    FrameLayout.LayoutParams(matchParent, matchParent, Gravity.CENTER).apply {
                        marginStart = dp(6)
                        marginEnd = dp(4)
                    }
                )
                setOnClickListener {
                    selectCategory(index)
                    onCategorySelected?.invoke(index)
                }
            }
            val holder = SidebarTabHolder(container, indicator, label)
            sidebarTabs.add(holder)
            sidebarList.addView(
                container,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)).apply {
                    if (index < categories.lastIndex) {
                        bottomMargin = dp(4)
                    }
                }
            )
        }
    }

    fun selectCategory(index: Int) {
        if (index !in sidebarTabs.indices) return
        if (selectedCategoryIndex in sidebarTabs.indices) {
            sidebarTabs[selectedCategoryIndex].apply {
                container.background = GradientDrawable().apply {
                    cornerRadius = dp(10f)
                    setColor(Color.TRANSPARENT)
                }
                container.elevation = 0f
                indicator.visibility = View.INVISIBLE
                label.setTextColor(theme.altKeyTextColor.alpha(0.82f))
                label.setTypeface(null, Typeface.NORMAL)
            }
        }
        selectedCategoryIndex = index
        sidebarTabs[index].apply {
            container.background = roundedKeyBg(theme.keyBackgroundColor, 10f, 0.24f)
            container.elevation = dp(1f)
            indicator.visibility = View.VISIBLE
            label.setTextColor(theme.accentKeyBackgroundColor)
            label.setTypeface(null, Typeface.BOLD)
        }
    }

    fun showSymbols(items: List<String>, spanCount: Int, scrollToTop: Boolean = true) {
        if (gridLayoutManager.spanCount != spanCount) {
            gridLayoutManager.spanCount = spanCount
        }
        gridAdapter.submitList(items, spanCount)
        emptyHint.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        if (scrollToTop) {
            recyclerView.scrollToPosition(0)
        }
    }

    fun setLocked(locked: Boolean) {
        if (locked) {
            lockIcon.imageResource = R.drawable.ic_lock_closed
            lockIcon.imageTintList = ColorStateList.valueOf(theme.accentKeyTextColor)
            lockButton.background = roundedKeyBg(theme.accentKeyBackgroundColor, 8f, 0f)
        } else {
            lockIcon.imageResource = R.drawable.ic_lock_open
            lockIcon.imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
            lockButton.background = roundedKeyBg(theme.altKeyBackgroundColor, 8f, 0.16f)
        }
    }

    private fun scrollPage(direction: Int) {
        val distance = maxOf(dp(96), recyclerView.height - dp(44))
        recyclerView.smoothScrollBy(0, direction * distance)
    }

    private inner class SymbolGridAdapter : RecyclerView.Adapter<SymbolGridAdapter.Holder>() {

        private var items: List<String> = emptyList()
        private var spanCount: Int = 4

        inner class Holder(
            val wrapper: FrameLayout,
            val card: FrameLayout,
            val textView: AutoScaleTextView
        ) : RecyclerView.ViewHolder(wrapper)

        @SuppressLint("NotifyDataSetChanged")
        fun submitList(newItems: List<String>, newSpanCount: Int) {
            items = newItems
            spanCount = newSpanCount
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val tv = AutoScaleTextView(parent.context).apply {
                scaleMode = AutoScaleTextView.Mode.Proportional
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(theme.keyTextColor)
                setPadding(dp(6), dp(2), dp(6), dp(2))
            }
            val card = FrameLayout(parent.context).apply {
                background = roundedKeyBg(theme.keyBackgroundColor, 8f, 0.2f)
                elevation = dp(0.8f)
                outlineProvider = ViewOutlineProvider.BACKGROUND
                clipToOutline = true
                foreground = pressFeedbackDrawable()
                addView(tv, FrameLayout.LayoutParams(matchParent, matchParent, gravityCenter))
            }
            val wrapper = FrameLayout(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48))
                setPadding(dp(3), dp(3), dp(3), dp(3))
                addView(card, FrameLayout.LayoutParams(matchParent, matchParent))
            }
            return Holder(wrapper, card, tv)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val sym = items[position]
            val textDip = when (spanCount) {
                2 -> 14f
                3 -> 15.5f
                else -> 19f
            }
            holder.textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, textDip)
            holder.textView.text = sym
            holder.card.setOnClickListener {
                onSymbolClick?.invoke(sym)
            }
        }
    }
}
