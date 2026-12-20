/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.popup

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.broadcast.PunctuationComponent
import org.fcitx.fcitx5.android.input.dependency.context
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.dependency.theme
import org.fcitx.fcitx5.android.input.keyboard.KeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyDef
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler
import org.mechdancer.dependency.manager.must
import splitties.dimensions.dp
import splitties.views.dsl.core.add
import splitties.views.dsl.core.frameLayout
import splitties.views.dsl.core.lParams
import java.util.LinkedList

class PopupComponent :
    UniqueComponent<PopupComponent>(), Dependent, ManagedHandler by managedHandler() {

    private val service by manager.inputMethodService()
    private val context by manager.context()
    private val theme by manager.theme()
    private val punctuation: PunctuationComponent by manager.must()

    private val showingEntryUi = HashMap<Int, PopupEntryUi>()
    private val dismissJobs = HashMap<Int, Job>()
    private val freeEntryUi = LinkedList<PopupEntryUi>()

    private val showingContainerUi = HashMap<Int, PopupContainerUi>()
    private var clearAllPillView: LinearLayout? = null
    private var clearAllPillIcon: ImageView? = null
    private var clearAllPillText: TextView? = null
    private var clearAllPillBg: GradientDrawable? = null

    private val popupWidth by lazy {
        context.dp(38)
    }
    private val popupPreviewHeight by lazy {
        context.dp(42)
    }
    private val popupPreviewGap by lazy {
        context.dp(6)
    }
    private val popupKeyHeight by lazy {
        context.dp(48)
    }
    private val popupRadius by lazy {
        context.dp(ThemeManager.prefs.keyRadius.getValue()).toFloat()
    }
    private val hideThreshold = 55L
    private val popupShowInterpolator = DecelerateInterpolator(1.8f)
    private val popupHideInterpolator = AccelerateInterpolator(1.5f)

    private val rootLocation = intArrayOf(0, 0)
    private val rootBounds: Rect = Rect()

    val root by lazy {
        context.frameLayout {
            // we want (0, 0) at top left
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            isClickable = false
            isFocusable = false

            addOnLayoutChangeListener { v, left, top, right, bottom, _, _, _, _ ->
                val (x, y) = rootLocation.also { v.getLocationInWindow(it) }
                val width = right - left
                val height = bottom - top
                rootBounds.set(x, y, x + width, y + height)
            }
        }
    }

    private fun positionPreviewPopup(popup: PopupEntryUi, bounds: Rect) {
        val targetWidth = maxOf(bounds.width() + context.dp(6), context.dp(40))
        val targetHeight = popupPreviewHeight
        val pad = context.dp(4)
        val rootW = if (rootBounds.width() > 0) rootBounds.width() else root.width
        val rawLeft = bounds.centerX() - rootBounds.left - targetWidth / 2
        val targetLeft = if (rootW > targetWidth + pad * 2) {
            rawLeft.coerceIn(pad, rootW - targetWidth - pad)
        } else {
            rawLeft.coerceAtLeast(0)
        }
        val targetTop = (bounds.top - rootBounds.top - targetHeight - popupPreviewGap)
            .coerceAtLeast(context.dp(2))
        val lp = (popup.root.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(targetWidth, targetHeight)
        lp.width = targetWidth
        lp.height = targetHeight
        lp.leftMargin = targetLeft
        lp.topMargin = targetTop
        popup.root.layoutParams = lp
    }

    private fun showPopup(viewId: Int, content: String, bounds: Rect) {
        showingEntryUi[viewId]?.apply {
            dismissJobs.remove(viewId)?.cancel()
            lastShowTime = System.currentTimeMillis()
            setText(content)
            positionPreviewPopup(this, bounds)
            root.animate().cancel()
            root.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(0f)
                .setDuration(60L)
                .setInterpolator(popupShowInterpolator)
                .start()
            return
        }
        val popup = (freeEntryUi.poll()
            ?: PopupEntryUi(context, theme, popupRadius)).apply {
            lastShowTime = System.currentTimeMillis()
            setText(content)
        }
        positionPreviewPopup(popup, bounds)
        popup.root.animate().cancel()
        popup.root.alpha = 0f
        popup.root.scaleX = 0.86f
        popup.root.scaleY = 0.86f
        popup.root.translationY = context.dp(8f)
        // make sure that popup.root does not have parent view before adding it under root container
        // it's wired that on some devices it would have a parent view despite it was newly created
        // or just polled from freeEntryUi
        if (popup.root.parent == null) {
            root.addView(popup.root)
        } else if (popup.root.parent !== root) {
            (popup.root.parent as? ViewGroup)?.removeView(popup.root)
            root.addView(popup.root)
        }
        showingEntryUi[viewId] = popup
        popup.root.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .translationY(0f)
            .setDuration(75L)
            .setInterpolator(popupShowInterpolator)
            .start()
    }

    private fun updatePopup(viewId: Int, content: String) {
        showingEntryUi[viewId]?.let { popup ->
            if (!popup.textView.text.contentEquals(content)) {
                popup.setText(content)
                popup.root.animate().cancel()
                popup.root.scaleX = 1.08f
                popup.root.scaleY = 1.08f
                popup.root.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(80L)
                    .setInterpolator(popupShowInterpolator)
                    .start()
            }
        }
    }

    private fun showKeyboard(viewId: Int, keyboard: KeyDef.Popup.Keyboard, bounds: Rect) {
        var keys: Array<String>
        var labels: Array<String>
        when (keyboard) {
            is KeyDef.Popup.Keyboard.Preset -> {
                val preset = PopupPreset[keyboard.label] ?: return
                keys = preset
                labels = if (keyboard.transformPunctuation && punctuation.enabled) {
                    Array(keys.size) { punctuation.transform(keys[it]) }
                } else keys
            }
            is KeyDef.Popup.Keyboard.Explicit -> {
                keys = keyboard.items
                labels = keyboard.items
            }
        }
        showingEntryUi[viewId]?.let {
            dismissPopupEntryImmediately(viewId, it)
        }
        val keyboardUi = PopupKeyboardUi(
            context,
            theme,
            rootBounds,
            bounds,
            { dismissPopup(viewId) },
            popupRadius,
            popupWidth,
            popupKeyHeight,
            bounds.height() + popupKeyHeight + context.dp(8),
            keys,
            labels
        )
        showPopupContainer(viewId, keyboardUi)
    }

    private fun showMenu(viewId: Int, menu: KeyDef.Popup.Menu, bounds: Rect) {
        showingEntryUi[viewId]?.let {
            dismissPopupEntryImmediately(viewId, it)
        }
        val menuUi = PopupMenuUi(
            context,
            theme,
            rootBounds,
            bounds,
            { dismissPopup(viewId) },
            menu.items,
        )
        showPopupContainer(viewId, menuUi)
    }

    private fun showPopupContainer(viewId: Int, ui: PopupContainerUi) {
        root.apply {
            add(ui.root, lParams {
                leftMargin = ui.triggerBounds.left + ui.offsetX - rootBounds.left
                topMargin = ui.triggerBounds.top + ui.offsetY - rootBounds.top
            })
        }
        showingContainerUi[viewId] = ui
    }

    private fun changeFocus(viewId: Int, x: Float, y: Float): Boolean {
        return showingContainerUi[viewId]?.changeFocus(x, y) ?: false
    }

    private fun triggerFocused(viewId: Int): KeyAction? {
        return showingContainerUi[viewId]?.onTrigger()
    }

    private fun dismissPopup(viewId: Int) {
        dismissPopupContainer(viewId)
        dismissJobs.remove(viewId)?.cancel()
        showingEntryUi[viewId]?.also {
            val timeLeft = it.lastShowTime + hideThreshold - System.currentTimeMillis()
            if (timeLeft <= 0L) {
                dismissPopupEntry(viewId, it)
            } else {
                dismissJobs[viewId] = service.lifecycleScope.launch {
                    delay(timeLeft)
                    dismissPopupEntry(viewId, it)
                    dismissJobs.remove(viewId)
                }
            }
        }
    }

    private fun dismissPopupContainer(viewId: Int) {
        showingContainerUi[viewId]?.also {
            showingContainerUi.remove(viewId)
            root.removeView(it.root)
        }
    }

    private fun dismissPopupEntry(viewId: Int, popup: PopupEntryUi) {
        popup.root.animate().cancel()
        popup.root.animate()
            .alpha(0f)
            .scaleX(0.92f)
            .scaleY(0.92f)
            .translationY(context.dp(4f))
            .setDuration(90L)
            .setInterpolator(popupHideInterpolator)
            .withEndAction {
                if (showingEntryUi[viewId] === popup) {
                    showingEntryUi.remove(viewId)
                    root.removeView(popup.root)
                    popup.root.alpha = 1f
                    popup.root.scaleX = 1f
                    popup.root.scaleY = 1f
                    popup.root.translationY = 0f
                    freeEntryUi.add(popup)
                }
            }
            .start()
    }

    private fun dismissPopupEntryImmediately(viewId: Int, popup: PopupEntryUi) {
        dismissJobs.remove(viewId)?.cancel()
        popup.root.animate().cancel()
        showingEntryUi.remove(viewId)
        root.removeView(popup.root)
        popup.root.alpha = 1f
        popup.root.scaleX = 1f
        popup.root.scaleY = 1f
        popup.root.translationY = 0f
        freeEntryUi.add(popup)
    }

    private fun showClearAllHint(bounds: Rect, highlighted: Boolean) {
        val pill = clearAllPillView ?: run {
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = context.dp(18f)
            }
            val icon = ImageView(context).apply {
                setImageResource(R.drawable.ic_baseline_delete_24)
            }
            val label = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                paint.isFakeBoldText = true
                includeFontPadding = false
            }
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = bg
                elevation = context.dp(4f)
                val hPad = context.dp(14)
                setPadding(hPad, 0, hPad, 0)
                val iconSize = context.dp(18)
                addView(icon, LinearLayout.LayoutParams(iconSize, iconSize))
                addView(
                    label,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginStart = context.dp(6)
                    }
                )
            }.also {
                clearAllPillView = it
                clearAllPillIcon = icon
                clearAllPillText = label
                clearAllPillBg = bg
            }
        }
        if (highlighted) {
            clearAllPillBg?.setColor(Color.parseColor("#E53935"))
            clearAllPillBg?.setStroke(0, Color.TRANSPARENT)
            clearAllPillIcon?.imageTintList = ColorStateList.valueOf(Color.WHITE)
            clearAllPillText?.setTextColor(Color.WHITE)
            clearAllPillText?.text = "松手清空"
        } else {
            clearAllPillBg?.setColor(theme.popupBackgroundColor)
            clearAllPillBg?.setStroke(context.dp(1).coerceAtLeast(1), theme.dividerColor)
            clearAllPillIcon?.imageTintList = ColorStateList.valueOf(theme.popupTextColor)
            clearAllPillText?.setTextColor(theme.popupTextColor)
            clearAllPillText?.text = "上滑清空"
        }
        val pillHeight = context.dp(36)
        pill.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(pillHeight, View.MeasureSpec.EXACTLY)
        )
        val pillWidth = pill.measuredWidth
        val pad = context.dp(8)
        val rootW = if (rootBounds.width() > 0) rootBounds.width() else root.width
        val maxLeft = (rootW - pillWidth - pad).coerceAtLeast(pad)
        val targetLeft = (bounds.centerX() - rootBounds.left - pillWidth / 2).coerceIn(pad, maxLeft)
        val targetTop = (bounds.top - rootBounds.top - pillHeight - context.dp(20)).coerceAtLeast(context.dp(4))
        val lp = (pill.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(pillWidth, pillHeight)
        lp.width = pillWidth
        lp.height = pillHeight
        lp.leftMargin = targetLeft
        lp.topMargin = targetTop
        pill.layoutParams = lp
        if (pill.parent == null) {
            root.addView(pill)
        } else if (pill.parent !== root) {
            (pill.parent as? ViewGroup)?.removeView(pill)
            root.addView(pill)
        }
    }

    private fun dismissClearAllHint() {
        clearAllPillView?.let {
            if (it.parent === root) {
                root.removeView(it)
            }
        }
    }

    fun dismissAll() {
        dismissClearAllHint()
        // avoid modifying collection while iterating
        dismissJobs.forEach { (_, job) ->
            job.cancel()
        }
        dismissJobs.clear()
        // too
        showingContainerUi.forEach { (_, container) ->
            root.removeView(container.root)
        }
        showingContainerUi.clear()
        // too too
        showingEntryUi.forEach { (_, entry) ->
            entry.root.animate().cancel()
            root.removeView(entry.root)
            entry.root.alpha = 1f
            entry.root.scaleX = 1f
            entry.root.scaleY = 1f
            entry.root.translationY = 0f
            freeEntryUi.add(entry)
        }
        showingEntryUi.clear()
    }

    val listener = PopupActionListener { action ->
        with(action) {
            when (this) {
                is PopupAction.ChangeFocusAction -> outResult = changeFocus(viewId, x, y)
                is PopupAction.DismissAction -> dismissPopup(viewId)
                is PopupAction.PreviewAction -> showPopup(viewId, content, bounds)
                is PopupAction.PreviewUpdateAction -> updatePopup(viewId, content)
                is PopupAction.ShowKeyboardAction -> showKeyboard(viewId, keyboard, bounds)
                is PopupAction.ShowMenuAction -> showMenu(viewId, menu, bounds)
                is PopupAction.TriggerAction -> outAction = triggerFocused(viewId)
                is PopupAction.ShowClearAllHintAction -> showClearAllHint(bounds, highlighted)
                is PopupAction.DismissClearAllHintAction -> dismissClearAllHint()
            }
        }
    }
}
