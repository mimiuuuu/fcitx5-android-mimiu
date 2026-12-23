/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2024-2025 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.FcitxEvent
import org.fcitx.fcitx5.android.daemon.FcitxConnection
import org.fcitx.fcitx5.android.data.InputFeedbacks
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.data.theme.ThemePrefs
import org.fcitx.fcitx5.android.utils.alpha
import org.fcitx.fcitx5.android.utils.navbarFrameHeight
import org.fcitx.fcitx5.android.utils.pressHighlightDrawable
import splitties.dimensions.dp
import splitties.views.backgroundColor
import splitties.views.dsl.constraintlayout.centerInParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.core.add
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.withTheme
import splitties.views.dsl.core.wrapContent
import kotlin.math.max

abstract class BaseInputView(
    val service: FcitxInputMethodService,
    val fcitx: FcitxConnection,
    val theme: Theme
) : ConstraintLayout(service) {

    /**
     * Update UI (from cached events in FcitxAPI) to match fcitx's state, before ready to receive real events
     */
    protected abstract fun onStartHandleFcitxEvent()

    protected abstract fun handleFcitxEvent(it: FcitxEvent<*>)

    private var eventHandlerJob: Job? = null

    private fun setupFcitxEventHandler() {
        eventHandlerJob = service.lifecycleScope.launch {
            fcitx.runImmediately { eventFlow }.collect {
                handleFcitxEvent(it)
            }
        }
    }

    var handleEvents = false
        set(value) {
            field = value
            if (field) {
                onStartHandleFcitxEvent()
                if (eventHandlerJob == null) {
                    setupFcitxEventHandler()
                }
            } else {
                dismissCandidateActionMenu()
                eventHandlerJob?.cancel()
                eventHandlerJob = null
            }
        }

    private fun triggerCandidateAction(idx: Int, actionIdx: Int) {
        fcitx.runIfReady { triggerCandidateAction(idx, actionIdx) }
    }

    private var candidateActionOverlay: FrameLayout? = null
    private var candidateActionJob: Job? = null

    protected open val candidateMenuAnchorView: View
        get() = this

    val themedContext = context.withTheme(R.style.Theme_InputViewTheme)

    private fun removeCandidateActionOverlay() {
        candidateActionOverlay?.let { overlay ->
            (overlay.parent as? ViewGroup)?.removeView(overlay)
        }
        candidateActionOverlay = null
    }

    fun dismissCandidateActionMenu() {
        candidateActionJob?.cancel()
        candidateActionJob = null
        removeCandidateActionOverlay()
    }

    fun showCandidateActionMenu(idx: Int, text: String, view: View) {
        dismissCandidateActionMenu()
        candidateActionJob = service.lifecycleScope.launch {
            val actions = fcitx.runOnReady { getCandidateActions(idx) }
            if (actions.isEmpty() || !isAttachedToWindow || !handleEvents) return@launch
            removeCandidateActionOverlay()
            InputFeedbacks.hapticFeedback(view, longPress = true)

            val card = LinearLayout(themedContext).apply {
                orientation = LinearLayout.VERTICAL
                minimumWidth = dp(180)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                elevation = dp(8f)
                background = GradientDrawable().apply {
                    cornerRadius = dp(12f)
                    setColor(theme.popupBackgroundColor)
                    setStroke(dp(1), theme.dividerColor.alpha(0.55f))
                }
                isClickable = true

                addView(
                    TextView(themedContext).apply {
                        this.text = text
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(theme.accentKeyBackgroundColor)
                        gravity = Gravity.CENTER
                        maxLines = 2
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(dp(8), dp(4), dp(8), dp(8))
                    },
                    LinearLayout.LayoutParams(matchParent, wrapContent)
                )

                actions.forEach { action ->
                    addView(
                        TextView(themedContext).apply {
                            this.text = action.text
                            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
                            setTextColor(theme.popupTextColor)
                            gravity = Gravity.CENTER
                            setPadding(dp(12), dp(10), dp(12), dp(10))
                            background = GradientDrawable().apply {
                                cornerRadius = dp(8f)
                                setColor(theme.altKeyBackgroundColor)
                            }
                            clipToOutline = true
                            foreground = pressHighlightDrawable(theme.keyPressHighlightColor)
                            setOnClickListener {
                                dismissCandidateActionMenu()
                                triggerCandidateAction(idx, action.id)
                            }
                        },
                        LinearLayout.LayoutParams(matchParent, wrapContent).apply {
                            topMargin = dp(6)
                        }
                    )
                }
            }

            val overlay = FrameLayout(themedContext).apply {
                backgroundColor = if (theme.isDark) 0x52000000 else 0x2E000000
                isClickable = true
                isFocusable = false
                setOnClickListener { dismissCandidateActionMenu() }
                addView(
                    card,
                    FrameLayout.LayoutParams(wrapContent, wrapContent, Gravity.CENTER).apply {
                        marginStart = dp(24)
                        marginEnd = dp(24)
                    }
                )
            }

            candidateActionOverlay = overlay
            val anchor = candidateMenuAnchorView
            if (anchor === this@BaseInputView) {
                add(overlay, lParams(matchParent, matchParent) {
                    centerInParent()
                })
            } else {
                val anchorId = if (anchor.id != View.NO_ID) {
                    anchor.id
                } else {
                    View.generateViewId().also { anchor.id = it }
                }
                add(overlay, lParams(matchConstraints, matchConstraints) {
                    topToTop = anchorId
                    bottomToBottom = anchorId
                    startToStart = anchorId
                    endToEnd = anchorId
                })
            }
            overlay.bringToFront()
        }
    }

    private val navbarBackground by ThemeManager.prefs.navbarBackground

    protected fun getNavBarBottomInset(windowInsets: WindowInsets): Int {
        if (navbarBackground != ThemePrefs.NavbarBackground.Full) {
            return 0
        }
        val insets = WindowInsetsCompat.toWindowInsetsCompat(windowInsets)
        // use navigation bar insets when available
        val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
        // in case navigation bar insets goes wrong (eg. on LineageOS 21+ with gesture navigation)
        // use mandatory system gesture insets
        val mandatory = insets.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures())
        var insetsBottom = max(navBars.bottom, mandatory.bottom)
        if (insetsBottom <= 0) {
            // check system gesture insets and fallback to navigation_bar_frame_height just in case
            val gesturesBottom = insets.getInsets(WindowInsetsCompat.Type.systemGestures()).bottom
            if (gesturesBottom > 0) {
                insetsBottom = max(gesturesBottom, context.navbarFrameHeight())
            }
        }
        return insetsBottom
    }

    private val ignoreSystemWindowInsets by AppPrefs.getInstance().advanced.ignoreSystemWindowInsets

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (ignoreSystemWindowInsets) {
            // suppress view's own onApplyWindowInsets
            setOnApplyWindowInsetsListener { _, insets -> insets }
        } else {
            // on API 35+, we must call requestApplyInsets() manually after replacing views,
            // otherwise View#onApplyWindowInsets won't be called. ¯\_(ツ)_/¯
            requestApplyInsets()
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != VISIBLE) {
            dismissCandidateActionMenu()
        }
    }

    override fun onDetachedFromWindow() {
        dismissCandidateActionMenu()
        handleEvents = false
        super.onDetachedFromWindow()
    }
}
