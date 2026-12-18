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
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.AutoScaleTextView
import org.fcitx.fcitx5.android.input.bar.KawaiiBarComponent
import org.fcitx.fcitx5.android.input.keyboard.CustomGestureView
import org.fcitx.fcitx5.android.utils.alpha
import org.fcitx.fcitx5.android.utils.pressHighlightDrawable
import org.fcitx.fcitx5.android.utils.rippleDrawable
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.constraintlayout.above
import splitties.views.dsl.constraintlayout.bottomOfParent
import splitties.views.dsl.constraintlayout.endOfParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.leftOfParent
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.constraintlayout.rightOfParent
import splitties.views.dsl.constraintlayout.topOfParent
import splitties.views.dsl.core.add
import splitties.views.dsl.core.matchParent
import splitties.views.imageResource

@SuppressLint("ViewConstructor")
class EmojiPanelLayout(
    context: Context,
    private val theme: Theme
) : ConstraintLayout(context) {

    enum class TabMode {
        Emoji, Kaomoji
    }

    data class Section(
        val label: String,
        val isRecent: Boolean,
        val items: List<String>
    )

    private sealed interface GridItem {
        data class Header(val title: String) : GridItem
        data class Entry(val text: String, val isKaomoji: Boolean) : GridItem
    }

    var onBackClick: (() -> Unit)? = null
    var onModeSelected: ((TabMode) -> Unit)? = null
    var onEntryClick: ((String) -> Unit)? = null
    var onBackspaceAction: (() -> Unit)? = null
    var onSendAction: (() -> Unit)? = null

    private val keyRipple by ThemeManager.prefs.keyRippleEffect

    private var currentMode = TabMode.Emoji
    private var spanCount = 8
    private var recentSectionIndex = -1
    private val sectionHeaderPositions = mutableListOf<Int>()
    private val categoryLabelButtons = mutableListOf<TextView>()
    private val categorySectionIndices = mutableListOf<Int>()
    private var activeCategoryListIndex = -1

    // Top bar views (returned via Window.onCreateBarExtension)
    private lateinit var emojiTabText: TextView
    private lateinit var emojiTabIndicator: View
    private lateinit var kaomojiTabText: TextView
    private lateinit var kaomojiTabIndicator: View

    fun createTopBarView(): View {
        val barHeight = dp(KawaiiBarComponent.HEIGHT)
        val wrapper = FrameLayout(context).apply {
            backgroundColor = theme.barColor
            layoutParams = ViewGroup.LayoutParams(matchParent, barHeight)
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val backButton = FrameLayout(context).apply {
            val icon = ImageView(context).apply {
                imageResource = R.drawable.ic_baseline_arrow_back_24
                imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            addView(icon, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
            background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
            else pressHighlightDrawable(theme.keyPressHighlightColor)
            contentDescription = context.getString(R.string.back_to_keyboard)
            setOnClickListener { onBackClick?.invoke() }
        }
        row.addView(backButton, LinearLayout.LayoutParams(dp(44), matchParent))

        fun makeModeTab(title: String, mode: TabMode): Pair<TextView, View> {
            val container = FrameLayout(context).apply {
                setPadding(dp(16), 0, dp(16), 0)
                background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
                else pressHighlightDrawable(theme.keyPressHighlightColor)
                setOnClickListener {
                    if (currentMode != mode) {
                        setTabMode(mode)
                        onModeSelected?.invoke(mode)
                    }
                }
            }
            val tv = TextView(context).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                gravity = Gravity.CENTER
            }
            val indicator = View(context).apply {
                background = GradientDrawable().apply {
                    cornerRadius = dp(2f)
                    setColor(theme.accentKeyBackgroundColor)
                }
            }
            container.addView(
                tv,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER
                )
            )
            container.addView(
                indicator,
                FrameLayout.LayoutParams(dp(28), dp(3), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            )
            row.addView(
                container,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, matchParent)
            )
            return tv to indicator
        }

        val (eTv, eInd) = makeModeTab("Emoji", TabMode.Emoji)
        emojiTabText = eTv
        emojiTabIndicator = eInd

        val (kTv, kInd) = makeModeTab("颜文字", TabMode.Kaomoji)
        kaomojiTabText = kTv
        kaomojiTabIndicator = kInd

        val bottomDivider = View(context).apply {
            backgroundColor = theme.dividerColor
        }
        wrapper.addView(row, FrameLayout.LayoutParams(matchParent, matchParent))
        wrapper.addView(
            bottomDivider,
            FrameLayout.LayoutParams(matchParent, dp(1), Gravity.BOTTOM)
        )
        updateTopTabsVisual()
        return wrapper
    }

    fun setTabMode(mode: TabMode) {
        currentMode = mode
        updateTopTabsVisual()
    }

    private fun updateTopTabsVisual() {
        if (!::emojiTabText.isInitialized) return
        val isEmoji = currentMode == TabMode.Emoji
        emojiTabText.apply {
            setTextColor(if (isEmoji) theme.accentKeyBackgroundColor else theme.altKeyTextColor)
            setTypeface(null, if (isEmoji) Typeface.BOLD else Typeface.NORMAL)
        }
        emojiTabIndicator.isVisible = isEmoji
        kaomojiTabText.apply {
            setTextColor(if (!isEmoji) theme.accentKeyBackgroundColor else theme.altKeyTextColor)
            setTypeface(null, if (!isEmoji) Typeface.BOLD else Typeface.NORMAL)
        }
        kaomojiTabIndicator.isVisible = !isEmoji
    }

    private val gridAdapter = EmojiGridAdapter()
    private val gridLayoutManager = GridLayoutManager(context, spanCount).apply {
        spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                return if (gridAdapter.isHeader(position)) spanCount else 1
            }
        }
    }

    private val recyclerView = RecyclerView(context).apply {
        layoutManager = gridLayoutManager
        adapter = gridAdapter
        itemAnimator = null
        clipToPadding = false
        setPadding(dp(4), dp(2), dp(4), dp(58))
        addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (sectionHeaderPositions.isEmpty()) return
                val firstVisible = gridLayoutManager.findFirstVisibleItemPosition()
                if (firstVisible == RecyclerView.NO_POSITION) return
                var sectionIdx = 0
                for (i in sectionHeaderPositions.indices) {
                    if (sectionHeaderPositions[i] <= firstVisible + 1) {
                        sectionIdx = i
                    } else {
                        break
                    }
                }
                highlightSectionInBottomBar(sectionIdx, autoScroll = true)
            }
        })
    }

    // Floating [ Backspace | Send ] capsule at bottom-right
    private val floatingPill = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = dp(20f)
            setColor(theme.popupBackgroundColor)
            setStroke(dp(1), theme.dividerColor.alpha(0.55f))
        }
        elevation = dp(4f)

        val backspaceBtn = CustomGestureView(context).apply {
            val icon = ImageView(context).apply {
                imageResource = R.drawable.ic_baseline_backspace_24
                imageTintList = ColorStateList.valueOf(theme.keyTextColor)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            addView(icon, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
            foreground = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
            else pressHighlightDrawable(theme.keyPressHighlightColor)
            contentDescription = context.getString(R.string.backspace)
            repeatEnabled = true
            onRepeatListener = { onBackspaceAction?.invoke() }
            setOnClickListener { onBackspaceAction?.invoke() }
        }
        val midDivider = View(context).apply {
            backgroundColor = theme.dividerColor
        }
        val sendBtn = FrameLayout(context).apply {
            val icon = ImageView(context).apply {
                imageResource = R.drawable.ic_baseline_send_24
                imageTintList = ColorStateList.valueOf(theme.accentKeyBackgroundColor)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            addView(icon, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
            foreground = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
            else pressHighlightDrawable(theme.keyPressHighlightColor)
            setOnClickListener { onSendAction?.invoke() }
        }

        addView(backspaceBtn, LinearLayout.LayoutParams(dp(46), dp(38)))
        addView(midDivider, LinearLayout.LayoutParams(dp(1), dp(18)))
        addView(sendBtn, LinearLayout.LayoutParams(dp(46), dp(38)))
    }

    // Bottom category bar: fixed recent icon + scrollable category chips
    private val recentButtonIcon = ImageView(context).apply {
        imageResource = R.drawable.ic_baseline_access_time_24
        imageTintList = ColorStateList.valueOf(theme.altKeyTextColor)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
    }

    private val recentButton = FrameLayout(context).apply {
        addView(recentButtonIcon, FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER))
        background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
        else pressHighlightDrawable(theme.keyPressHighlightColor)
        setOnClickListener {
            val targetSection = if (recentSectionIndex >= 0) recentSectionIndex else 0
            scrollToSection(targetSection)
        }
    }

    private val categoryStripContainer = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private val categoryScroll = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        addView(
            categoryStripContainer,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private val bottomBarDivider = View(context).apply {
        backgroundColor = theme.dividerColor
    }

    private val bottomBar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        backgroundColor = theme.barColor
        addView(recentButton, LinearLayout.LayoutParams(dp(44), matchParent))
        addView(
            View(context).apply { backgroundColor = theme.dividerColor },
            LinearLayout.LayoutParams(dp(1), dp(18))
        )
        addView(categoryScroll, LinearLayout.LayoutParams(0, matchParent, 1f))
    }

    init {
        backgroundColor = theme.backgroundColor

        add(recyclerView, lParams(matchConstraints, matchConstraints) {
            leftOfParent()
            rightOfParent()
            topOfParent()
            above(bottomBarDivider)
        })
        add(floatingPill, lParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) {
            endOfParent(dp(10))
            above(bottomBarDivider, dp(8))
        })
        add(bottomBarDivider, lParams(matchConstraints, dp(1)) {
            leftOfParent()
            rightOfParent()
            above(bottomBar)
        })
        add(bottomBar, lParams(matchConstraints, dp(40)) {
            leftOfParent()
            rightOfParent()
            bottomOfParent()
        })
    }

    fun submitSections(sections: List<Section>, columns: Int, scrollToTop: Boolean = true) {
        spanCount = columns
        gridLayoutManager.spanCount = columns

        val items = mutableListOf<GridItem>()
        sectionHeaderPositions.clear()
        recentSectionIndex = -1
        categoryStripContainer.removeAllViews()
        categoryLabelButtons.clear()
        categorySectionIndices.clear()
        activeCategoryListIndex = -1

        val isKaomojiMode = currentMode == TabMode.Kaomoji
        sections.forEachIndexed { secIndex, sec ->
            sectionHeaderPositions.add(items.size)
            items.add(GridItem.Header(sec.label))
            sec.items.forEach { entry ->
                items.add(GridItem.Entry(entry, isKaomojiMode))
            }
            if (sec.isRecent) {
                recentSectionIndex = secIndex
            } else {
                val chip = TextView(context).apply {
                    text = sec.label
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                    gravity = Gravity.CENTER
                    setTextColor(theme.altKeyTextColor)
                    minWidth = dp(48)
                    setPadding(dp(12), 0, dp(12), 0)
                    background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
                    else pressHighlightDrawable(theme.keyPressHighlightColor)
                    setOnClickListener {
                        scrollToSection(secIndex)
                    }
                }
                categoryLabelButtons.add(chip)
                categorySectionIndices.add(secIndex)
                categoryStripContainer.addView(
                    chip,
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, matchParent)
                )
            }
        }

        gridAdapter.submitList(items)
        if (scrollToTop) {
            gridLayoutManager.scrollToPositionWithOffset(0, 0)
            highlightSectionInBottomBar(0, autoScroll = true)
        }
    }

    private fun scrollToSection(sectionIndex: Int) {
        val headerPos = sectionHeaderPositions.getOrNull(sectionIndex) ?: return
        gridLayoutManager.scrollToPositionWithOffset(headerPos, 0)
        highlightSectionInBottomBar(sectionIndex, autoScroll = true)
    }

    private fun highlightSectionInBottomBar(sectionIndex: Int, autoScroll: Boolean) {
        val isRecentActive = recentSectionIndex >= 0 && sectionIndex == recentSectionIndex
        recentButtonIcon.imageTintList = ColorStateList.valueOf(
            if (isRecentActive) theme.accentKeyBackgroundColor else theme.altKeyTextColor
        )
        val chipIdx = categorySectionIndices.indexOf(sectionIndex)
        if (chipIdx == activeCategoryListIndex && !isRecentActive) return

        if (activeCategoryListIndex in categoryLabelButtons.indices) {
            categoryLabelButtons[activeCategoryListIndex].apply {
                setTextColor(theme.altKeyTextColor)
                setTypeface(null, Typeface.NORMAL)
            }
        }
        activeCategoryListIndex = chipIdx
        if (chipIdx in categoryLabelButtons.indices) {
            val activeChip = categoryLabelButtons[chipIdx]
            activeChip.apply {
                setTextColor(theme.accentKeyBackgroundColor)
                setTypeface(null, Typeface.BOLD)
            }
            if (autoScroll) {
                categoryScroll.post {
                    val targetX = activeChip.left - (categoryScroll.width - activeChip.width) / 2
                    categoryScroll.smoothScrollTo(targetX.coerceAtLeast(0), 0)
                }
            }
        }
    }

    private inner class EmojiGridAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private var items: List<GridItem> = emptyList()

        private val viewTypeHeader = 0
        private val viewTypeEmoji = 1
        private val viewTypeKaomoji = 2

        inner class HeaderHolder(val label: TextView) : RecyclerView.ViewHolder(label)
        inner class EmojiHolder(val cell: FrameLayout, val tv: TextView) : RecyclerView.ViewHolder(cell)
        inner class KaomojiHolder(val cell: FrameLayout, val tv: AutoScaleTextView) : RecyclerView.ViewHolder(cell)

        fun isHeader(position: Int): Boolean = items.getOrNull(position) is GridItem.Header

        @SuppressLint("NotifyDataSetChanged")
        fun submitList(newItems: List<GridItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun getItemViewType(position: Int): Int {
            return when (val item = items[position]) {
                is GridItem.Header -> viewTypeHeader
                is GridItem.Entry -> if (item.isKaomoji) viewTypeKaomoji else viewTypeEmoji
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return when (viewType) {
                viewTypeHeader -> {
                    val tv = TextView(parent.context).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                        setTextColor(theme.altKeyTextColor)
                        setPadding(dp(10), dp(8), dp(10), dp(4))
                        layoutParams = ViewGroup.LayoutParams(matchParent, ViewGroup.LayoutParams.WRAP_CONTENT)
                    }
                    HeaderHolder(tv)
                }
                viewTypeKaomoji -> {
                    val tv = AutoScaleTextView(parent.context).apply {
                        scaleMode = AutoScaleTextView.Mode.Proportional
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
                        gravity = Gravity.CENTER
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        setTextColor(theme.keyTextColor)
                        setPadding(dp(6), dp(2), dp(6), dp(2))
                    }
                    val cell = FrameLayout(parent.context).apply {
                        layoutParams = ViewGroup.LayoutParams(matchParent, dp(44))
                        background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
                        else pressHighlightDrawable(theme.keyPressHighlightColor)
                        addView(tv, FrameLayout.LayoutParams(matchParent, matchParent, Gravity.CENTER))
                    }
                    KaomojiHolder(cell, tv)
                }
                else -> {
                    val tv = TextView(parent.context).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 24f)
                        gravity = Gravity.CENTER
                        includeFontPadding = false
                    }
                    val cell = FrameLayout(parent.context).apply {
                        layoutParams = ViewGroup.LayoutParams(matchParent, dp(44))
                        background = if (keyRipple) rippleDrawable(theme.keyPressHighlightColor)
                        else pressHighlightDrawable(theme.keyPressHighlightColor)
                        addView(tv, FrameLayout.LayoutParams(matchParent, matchParent, Gravity.CENTER))
                    }
                    EmojiHolder(cell, tv)
                }
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val item = items[position]) {
                is GridItem.Header -> (holder as HeaderHolder).label.text = item.title
                is GridItem.Entry -> {
                    if (item.isKaomoji) {
                        val h = holder as KaomojiHolder
                        h.tv.text = item.text
                        h.cell.setOnClickListener { onEntryClick?.invoke(item.text) }
                    } else {
                        val h = holder as EmojiHolder
                        h.tv.text = item.text
                        h.cell.setOnClickListener { onEntryClick?.invoke(item.text) }
                    }
                }
            }
        }
    }
}
