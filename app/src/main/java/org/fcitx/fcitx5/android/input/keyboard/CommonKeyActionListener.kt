/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2024 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.input.keyboard

import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.fcitx.fcitx5.android.core.Action
import org.fcitx.fcitx5.android.core.FcitxAPI
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.core.KeySym
import org.fcitx.fcitx5.android.core.ScancodeMapping
import org.fcitx.fcitx5.android.daemon.launchOnReady
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcaster
import org.fcitx.fcitx5.android.input.broadcast.PreeditEmptyStateComponent
import org.fcitx.fcitx5.android.input.candidates.horizontal.HorizontalCandidateComponent
import org.fcitx.fcitx5.android.input.dependency.context
import org.fcitx.fcitx5.android.input.dependency.fcitx
import org.fcitx.fcitx5.android.input.dependency.inputMethodService
import org.fcitx.fcitx5.android.input.dialog.AddMoreInputMethodsPrompt
import org.fcitx.fcitx5.android.input.dialog.InputMethodPickerDialog
import org.fcitx.fcitx5.android.input.keyboard.CommonKeyActionListener.BackspaceSwipeState.Reset
import org.fcitx.fcitx5.android.input.keyboard.CommonKeyActionListener.BackspaceSwipeState.Selection
import org.fcitx.fcitx5.android.input.keyboard.CommonKeyActionListener.BackspaceSwipeState.Stopped
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.ClearAllTextAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.CommitAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.DeleteSelectionAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.FcitxKeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.LangSwitchAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.MoveSelectionAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.PickerSwitchAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.QuickPhraseAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.ShowInputMethodPickerAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.SpaceLongPressAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.SpaceSwipeLangSwitchAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.SymAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.ToggleCnEnAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.ToggleJpKanaAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.TransposeLastKeyAction
import org.fcitx.fcitx5.android.input.keyboard.KeyAction.UnicodeAction
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import org.fcitx.fcitx5.android.input.wm.InputWindowManager
import org.fcitx.fcitx5.android.utils.switchToNextIME
import org.mechdancer.dependency.Dependent
import org.mechdancer.dependency.UniqueComponent
import org.mechdancer.dependency.manager.ManagedHandler
import org.mechdancer.dependency.manager.managedHandler
import org.mechdancer.dependency.manager.must

class CommonKeyActionListener :
    UniqueComponent<CommonKeyActionListener>(), Dependent, ManagedHandler by managedHandler() {

    enum class BackspaceSwipeState {
        Stopped, Selection, Reset
    }

    private val context by manager.context()
    private val fcitx by manager.fcitx()
    private val service by manager.inputMethodService()
    private val preeditState: PreeditEmptyStateComponent by manager.must()
    private val broadcaster: InputBroadcaster by manager.must()
    private val horizontalCandidate: HorizontalCandidateComponent by manager.must()
    private val windowManager: InputWindowManager by manager.must()

    private var lastPickerType by AppPrefs.getInstance().internal.lastPickerType

    private val kbdPrefs = AppPrefs.getInstance().keyboard

    private val spaceKeyLongPressBehavior by kbdPrefs.spaceKeyLongPressBehavior
    private val langSwitchKeyBehavior by kbdPrefs.langSwitchKeyBehavior

    private var backspaceSwipeState = Stopped

    private var lastChineseImeUniqueName: String? = null
    private var lastNonEnglishImeUniqueName: String? = null

    companion object {
        fun isEnglishIme(ime: InputMethodEntry): Boolean =
            ime.uniqueName == "keyboard-us" ||
                (ime.uniqueName.startsWith("keyboard-") && ime.languageCode.startsWith("en"))

        fun isJapaneseAnthy(ime: InputMethodEntry): Boolean =
            ime.uniqueName == "anthy" ||
                (ime.languageCode.startsWith("ja") && ime.uniqueName.contains("anthy", ignoreCase = true))

        suspend fun onCandidateSelected(fcitxApi: FcitxAPI, idx: Int, @Suppress("UNUSED_PARAMETER") text: String) {
            fcitxApi.select(idx)
            val ime = fcitxApi.inputMethodEntryCached
            if (
                isJapaneseAnthy(ime) &&
                (fcitxApi.clientPreeditCached.isNotEmpty() || fcitxApi.inputPanelCached.preedit.isNotEmpty())
            ) {
                fcitxApi.sendKey(KeySym(FcitxKeyMapping.FcitxKey_Return), KeyStates.Virtual)
            }
        }

        fun isAnthyKatakanaMode(actions: Array<Action>): Boolean {
            val modeAction = actions.find { it.name == "anthy-input-mode" } ?: return false
            return modeAction.shortText.startsWith("ア") ||
                modeAction.shortText.startsWith("ｱ") ||
                modeAction.menu?.any {
                    (it.name == "anthy-input-mode-katakana" || it.name == "anthy-input-mode-half-katakana") && it.isChecked
                } == true
        }
    }

    private fun InputMethodEntry.isEnglishIme(): Boolean = Companion.isEnglishIme(this)

    private fun InputMethodEntry.isChineseIme(): Boolean =
        languageCode.startsWith("zh")

    private fun shouldAutoOpenAnthyCandidates(preedit: String): Boolean =
        preedit.isNotEmpty() && !(preedit.last() in 'a'..'z' || preedit.last() in 'A'..'Z')

    private suspend fun FcitxAPI.refreshAnthyCandidatesIfReady() {
        if (!isJapaneseAnthy(inputMethodEntryCached)) return
        if (isAnthyKatakanaMode(statusArea())) return
        val preedit = clientPreeditCached.toString().ifEmpty { inputPanelCached.preedit.toString() }
        if (shouldAutoOpenAnthyCandidates(preedit)) {
            sendKey(KeySym(FcitxKeyMapping.FcitxKey_Down), KeyStates.Virtual)
            sendKey(KeySym(FcitxKeyMapping.FcitxKey_Up), KeyStates.Virtual)
        }
    }

    // there should be a new fcitx API for this
    private suspend fun FcitxAPI.commitAndReset() {
        if (inputMethodEntryCached.languageCode.startsWith("zh")) {
            // Chinese: select 1st candidate, except prediction candidates
            if (clientPreeditCached.isNotEmpty() || inputPanelCached.preedit.isNotEmpty()) {
                // preedit not empty, maybe there are candidates to select ...
                select(0)
            }
        } else {
            // Other languages: commit preedit as-is
            service.finishComposing()
        }
        reset()
    }

    private fun showInputMethodPicker() {
        fcitx.launchOnReady {
            service.lifecycleScope.launch {
                service.showDialog(InputMethodPickerDialog.build(it, service, context))
            }
        }
    }

    val listener by lazy {
        KeyActionListener { action, _ ->
            when (action) {
                is FcitxKeyAction -> service.postFcitxJob {
                    sendKey(action.act, action.states.states, action.code)
                    refreshAnthyCandidatesIfReady()
                }
                is TransposeLastKeyAction -> service.postFcitxJob {
                    sendKey(KeySym(FcitxKeyMapping.FcitxKey_BackSpace), KeyStates.Virtual)
                    sendKey(
                        action.first,
                        KeyStates.Virtual.states,
                        ScancodeMapping.charToScancode(action.first[0])
                    )
                    sendKey(
                        action.second,
                        KeyStates.Virtual.states,
                        ScancodeMapping.charToScancode(action.second[0])
                    )
                }
                is SymAction -> service.postFcitxJob {
                    if (action.sym.sym == FcitxKeyMapping.FcitxKey_BackSpace) {
                        val hasPreedit =
                            clientPreeditCached.isNotEmpty() || inputPanelCached.preedit.isNotEmpty()
                        val hasPredictionOnly = !hasPreedit && horizontalCandidate.adapter.total > 0
                        if (hasPredictionOnly) {
                            reset()
                            service.lifecycleScope.launch {
                                service.handleBackspaceKey()
                            }
                            return@postFcitxJob
                        }
                    }
                    sendKey(action.sym, action.states)
                    if (action.sym.sym == FcitxKeyMapping.FcitxKey_BackSpace) {
                        refreshAnthyCandidatesIfReady()
                    }
                }
                is CommitAction -> service.postFcitxJob {
                    commitAndReset()
                    service.lifecycleScope.launch { service.commitText(action.text) }
                }
                is QuickPhraseAction -> service.postFcitxJob {
                    commitAndReset()
                    triggerQuickPhrase()
                }
                is UnicodeAction -> service.postFcitxJob {
                    commitAndReset()
                    triggerUnicode()
                }
                is LangSwitchAction -> {
                    when (langSwitchKeyBehavior) {
                        LangSwitchBehavior.Enumerate -> {
                            service.postFcitxJob {
                                if (enabledIme().size < 2) {
                                    service.lifecycleScope.launch {
                                        service.showDialog(AddMoreInputMethodsPrompt.build(context))
                                    }
                                } else {
                                    enumerateIme()
                                }
                            }
                        }
                        LangSwitchBehavior.ToggleActivate -> {
                            service.postFcitxJob {
                                toggleIme()
                            }
                        }
                        LangSwitchBehavior.NextInputMethodApp -> {
                            service.switchToNextIME()
                        }
                    }
                }
                is ShowInputMethodPickerAction -> showInputMethodPicker()
                is MoveSelectionAction -> {
                    when (backspaceSwipeState) {
                        Stopped -> {
                            backspaceSwipeState = if (
                                preeditState.isEmpty &&
                                horizontalCandidate.adapter.total <= 0 // total is -1 on initialization
                            ) {
                                service.applySelectionOffset(action.start, action.end)
                                Selection
                            } else {
                                Reset
                            }
                        }
                        Selection -> {
                            service.applySelectionOffset(action.start, action.end)
                        }
                        Reset -> {}
                    }
                }
                is DeleteSelectionAction -> {
                    when (backspaceSwipeState) {
                        Stopped -> {}
                        Selection -> service.deleteSelection()
                        Reset -> if (action.totalCnt < 0) { // swipe left
                            service.postFcitxJob { reset() }
                        }
                    }
                    backspaceSwipeState = Stopped
                }
                is PickerSwitchAction -> {
                    // update lastSymbolType only when specified explicitly
                    val key = action.key?.also { k -> lastPickerType = k.name }
                        ?: runCatching { PickerWindow.Key.valueOf(lastPickerType) }.getOrNull()
                        ?: PickerWindow.Key.Emoji
                    ContextCompat.getMainExecutor(service).execute {
                        windowManager.attachWindow(key)
                    }
                }
                is SpaceLongPressAction -> {
                    when (spaceKeyLongPressBehavior) {
                        SpaceLongPressBehavior.None -> {}
                        SpaceLongPressBehavior.Enumerate -> service.postFcitxJob {
                            enumerateIme()
                        }
                        SpaceLongPressBehavior.ToggleActivate -> service.postFcitxJob {
                            toggleIme()
                        }
                        SpaceLongPressBehavior.ShowPicker -> showInputMethodPicker()
                    }
                }
                is SpaceSwipeLangSwitchAction -> service.postFcitxJob {
                    val enabled = enabledIme()
                    if (enabled.size < 2) {
                        service.lifecycleScope.launch {
                            service.showDialog(AddMoreInputMethodsPrompt.build(context))
                        }
                        return@postFcitxJob
                    }
                    val nonEn = enabled.filter { !it.isEnglishIme() }
                    val ring = if (nonEn.size >= 2) nonEn else enabled.toList()
                    val cur = currentIme()
                    if (!cur.isEnglishIme()) {
                        lastNonEnglishImeUniqueName = cur.uniqueName
                        if (cur.isChineseIme()) {
                            lastChineseImeUniqueName = cur.uniqueName
                        }
                    }
                    val anchorUnique = if (!cur.isEnglishIme()) cur.uniqueName else lastNonEnglishImeUniqueName
                    val curIdx = ring.indexOfFirst { it.uniqueName == anchorUnique }.let {
                        if (it >= 0) it else 0
                    }
                    val delta = if (action.forward) 1 else -1
                    val nextIme = ring[(curIdx + delta + ring.size) % ring.size]
                    commitAndReset()
                    lastNonEnglishImeUniqueName = nextIme.uniqueName
                    if (nextIme.isChineseIme()) {
                        lastChineseImeUniqueName = nextIme.uniqueName
                    }
                    activateIme(nextIme.uniqueName)
                }
                is ToggleCnEnAction -> service.postFcitxJob {
                    val enabled = enabledIme()
                    val cur = currentIme()
                    val enIme = enabled.firstOrNull { it.uniqueName == "keyboard-us" }
                        ?: enabled.firstOrNull { it.isEnglishIme() }
                    val zhIme = enabled.firstOrNull { it.uniqueName == lastChineseImeUniqueName }
                        ?: enabled.firstOrNull { it.isChineseIme() }
                    if (cur.isEnglishIme()) {
                        commitAndReset()
                        if (zhIme != null) {
                            lastChineseImeUniqueName = zhIme.uniqueName
                            lastNonEnglishImeUniqueName = zhIme.uniqueName
                            activateIme(zhIme.uniqueName)
                        } else {
                            toggleIme()
                        }
                    } else {
                        if (cur.isChineseIme()) {
                            lastChineseImeUniqueName = cur.uniqueName
                        }
                        lastNonEnglishImeUniqueName = cur.uniqueName
                        if (clientPreeditCached.isNotEmpty() || inputPanelCached.preedit.isNotEmpty()) {
                            if (cur.isChineseIme()) {
                                sendKey(KeySym(FcitxKeyMapping.FcitxKey_Return), KeyStates.Virtual)
                                if (clientPreeditCached.isNotEmpty() || inputPanelCached.preedit.isNotEmpty()) {
                                    reset()
                                }
                            } else {
                                commitAndReset()
                            }
                        }
                        if (enIme != null) {
                            activateIme(enIme.uniqueName)
                        } else {
                            toggleIme()
                        }
                    }
                }
                is ToggleJpKanaAction -> service.postFcitxJob {
                    val preedit = clientPreeditCached.toString().ifEmpty { inputPanelCached.preedit.toString() }
                    if (preedit.isNotEmpty()) {
                        val hasKatakana = preedit.any { it in '\u30A1'..'\u30FA' }
                        val hasHiragana = preedit.any { it in '\u3041'..'\u3096' }
                        val targetSym = if (hasKatakana && !hasHiragana) {
                            FcitxKeyMapping.FcitxKey_F6
                        } else {
                            FcitxKeyMapping.FcitxKey_F7
                        }
                        sendKey(KeySym(targetSym), KeyStates.Virtual)
                    } else {
                        val actions = statusArea()
                        val isKatakana = isAnthyKatakanaMode(actions)
                        // 1) Switch conversion mode FIRST (setConversionMode calls state->configure() which resets inputMode)
                        val convAction = actions.find { it.name == "anthy-conversion-mode" }
                        val targetConvName = if (isKatakana) "anthy-conversion-mode-multi-imm" else "anthy-conversion-mode-multi"
                        convAction?.menu?.find { it.name == targetConvName }?.let { activateAction(it.id) }
                        // 2) Switch input mode SECOND so Katakana/Hiragana sticks cleanly
                        val modeAction = statusArea().find { it.name == "anthy-input-mode" }
                        val targetModeName = if (isKatakana) "anthy-input-mode-hiragana" else "anthy-input-mode-katakana"
                        val targetModeChild = modeAction?.menu?.find { it.name == targetModeName }
                        if (targetModeChild != null) {
                            activateAction(targetModeChild.id)
                        } else {
                            sendKey(KeySym(FcitxKeyMapping.FcitxKey_Hiragana_Katakana), KeyStates.Virtual)
                        }
                        val refreshed = statusArea()
                        service.lifecycleScope.launch {
                            broadcaster.onStatusAreaUpdate(refreshed)
                        }
                    }
                }
                is ClearAllTextAction -> service.postFcitxJob {
                    reset()
                    service.lifecycleScope.launch { service.clearAllText() }
                }
                else -> {}
            }
        }
    }
}
