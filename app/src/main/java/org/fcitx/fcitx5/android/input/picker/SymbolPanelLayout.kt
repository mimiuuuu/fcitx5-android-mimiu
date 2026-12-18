/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.picker

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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
import splitties.views.dsl.constraintlayout.below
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

    private val sidebarTabs = mutableListOf<TextView>()
    private var selectedCategoryIndex = -1

    private val sidebarList = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    private val sidebarScroll = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        backgroundColor = theme.altKeyBackgroundColor
        addView(
            sidebarList,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private val verticalDivider = View(context).apply {
        backgroundColor = theme.dividerColor
    }

    private val horizontalDivider = View(context).apply {
        backgroundColor = theme.dividerColor
    }

    private val gridLayoutManager = GridLayoutManager(context, 4)
    private val gridAdapter = SymbolGridAdapter()

    val recyclerView = RecyclerView(context).apply {
        layoutManager = gridLayoutManager
        adapter = gridAdapter
        backgroundColor = theme.keyBackgroundColor
        itemAnimator = null
    }

    private val lockIcon = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        imageResource = R.drawable.ic_lock_open
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
    }

    private val lockButton = FrameLayout(context).apply {
        val iconSize = dp(22)
        addView(
            lockIcon,
            FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
        )
        foreground = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
        else pressHighlightDrawable(theme.keyPressHighlightColor)
        contentDescription = context.getString(R.string.symbol_panel_lock)
        setOnClickListener { onLockClick?.invoke() }
    }

    private val pageUpButton = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        imageResource = R.drawable.ic_baseline_expand_less_24
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
        setPadding(0, dp(10), 0, dp(10))
        background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
        else pressHighlightDrawable(theme.keyPressHighlightColor)
        setOnClickListener { scrollPage(-1) }
    }

    private val pageDownButton = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        imageResource = R.drawable.ic_baseline_expand_more_24
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
        setPadding(0, dp(10), 0, dp(10))
        background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
        else pressHighlightDrawable(theme.keyPressHighlightColor)
        setOnClickListener { scrollPage(1) }
    }

    private val backspaceIcon = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        imageResource = R.drawable.ic_baseline_backspace_24
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
    }

    private val backspaceButton = CustomGestureView(context).apply {
        val iconSize = dp(22)
        addView(
            backspaceIcon,
            FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
        )
        foreground = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
        else pressHighlightDrawable(theme.keyPressHighlightColor)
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
        background = GradientDrawable().apply {
            cornerRadius = dp(6f)
            setColor(theme.accentKeyBackgroundColor)
        }
        foreground = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
        else pressHighlightDrawable(theme.keyPressHighlightColor)
        setOnClickListener { onReturnClick?.invoke() }
    }

    private val bottomBar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        backgroundColor = theme.altKeyBackgroundColor
        setPadding(dp(4), dp(4), dp(4), dp(4))
        addView(lockButton, LinearLayout.LayoutParams(0, matchParent, 1f).apply {
            marginEnd = dp(2)
        })
        addView(pageUpButton, LinearLayout.LayoutParams(0, matchParent, 1f))
        addView(pageDownButton, LinearLayout.LayoutParams(0, matchParent, 1f))
        addView(backspaceButton, LinearLayout.LayoutParams(0, matchParent, 1f))
        addView(returnButton, LinearLayout.LayoutParams(0, matchParent, 1.3f).apply {
            marginStart = dp(4)
        })
    }

    init {
        backgroundColor = theme.backgroundColor

        add(sidebarScroll, lParams(dp(64), matchConstraints) {
            leftOfParent()
            topOfParent()
            above(horizontalDivider)
        })
        add(verticalDivider, lParams(dp(1), matchConstraints) {
            leftToRightOf(sidebarScroll)
            topOfParent()
            above(horizontalDivider)
        })
        add(recyclerView, lParams(matchConstraints, matchConstraints) {
            leftToRightOf(verticalDivider)
            rightOfParent()
            topOfParent()
            above(horizontalDivider)
        })
        add(horizontalDivider, lParams(matchConstraints, dp(1)) {
            leftOfParent()
            rightOfParent()
            above(bottomBar)
        })
        add(bottomBar, lParams(matchConstraints, dp(48)) {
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
            val tab = TextView(context).apply {
                text = category.label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                setTextColor(theme.altKeyTextColor)
                foreground = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
                else pressHighlightDrawable(theme.keyPressHighlightColor)
                setOnClickListener {
                    selectCategory(index)
                    onCategorySelected?.invoke(index)
                }
            }
            sidebarTabs.add(tab)
            sidebarList.addView(
                tab,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44))
            )
        }
    }

    fun selectCategory(index: Int) {
        if (index !in sidebarTabs.indices) return
        if (selectedCategoryIndex in sidebarTabs.indices) {
            sidebarTabs[selectedCategoryIndex].apply {
                backgroundColor = android.graphics.Color.TRANSPARENT
                setTextColor(theme.altKeyTextColor)
                setTypeface(null, Typeface.NORMAL)
            }
        }
        selectedCategoryIndex = index
        sidebarTabs[index].apply {
            backgroundColor = theme.keyBackgroundColor
            setTextColor(theme.accentKeyBackgroundColor)
            setTypeface(null, Typeface.BOLD)
        }
    }

    fun showSymbols(items: List<String>, spanCount: Int, scrollToTop: Boolean = true) {
        if (gridLayoutManager.spanCount != spanCount) {
            gridLayoutManager.spanCount = spanCount
        }
        gridAdapter.submitList(items, spanCount)
        if (scrollToTop) {
            recyclerView.scrollToPosition(0)
        }
    }

    fun setLocked(locked: Boolean) {
        if (locked) {
            lockIcon.imageResource = R.drawable.ic_lock_closed
            lockIcon.imageTintList = ColorStateList.valueOf(theme.accentKeyTextColor)
            lockButton.background = GradientDrawable().apply {
                cornerRadius = dp(6f)
                setColor(theme.accentKeyBackgroundColor)
            }
        } else {
            lockIcon.imageResource = R.drawable.ic_lock_open
            lockIcon.imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
            lockButton.background = null
        }
    }

    private fun scrollPage(direction: Int) {
        val distance = maxOf(dp(96), recyclerView.height - dp(44))
        recyclerView.smoothScrollBy(0, direction * distance)
    }

    private inner class SymbolGridAdapter : RecyclerView.Adapter<SymbolGridAdapter.Holder>() {

        private var items: List<String> = emptyList()
        private var spanCount: Int = 4

        inner class Holder(val cell: FrameLayout, val textView: AutoScaleTextView) :
            RecyclerView.ViewHolder(cell)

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
                setPadding(dp(4), dp(2), dp(4), dp(2))
            }
            val cell = FrameLayout(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48))
                background = GradientDrawable().apply {
                    setColor(theme.keyBackgroundColor)
                    setStroke(dp(1), theme.dividerColor.alpha(0.35f))
                }
                foreground = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
                else pressHighlightDrawable(theme.keyPressHighlightColor)
                addView(tv, FrameLayout.LayoutParams(matchParent, matchParent, gravityCenter))
            }
            return Holder(cell, tv)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val sym = items[position]
            val textDip = when (spanCount) {
                2 -> 14f
                3 -> 15f
                else -> 18f
            }
            holder.textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, textDip)
            holder.textView.text = sym
            holder.cell.setOnClickListener {
                onSymbolClick?.invoke(sym)
            }
        }
    }
}
