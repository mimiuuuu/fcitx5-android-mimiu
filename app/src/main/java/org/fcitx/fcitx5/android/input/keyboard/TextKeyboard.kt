/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import androidx.annotation.Keep
import androidx.core.view.allViews
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.Action
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.FcitxKeyMapping
import org.fcitx.fcitx5.android.core.KeyState
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.core.ScancodeMapping
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.popup.PopupAction
import splitties.dimensions.dp
import splitties.views.existingOrNewId
import splitties.views.imageResource

@SuppressLint("ViewConstructor")
class TextKeyboard(
    context: Context,
    theme: Theme
) : BaseKeyboard(context, theme, Layout) {

    enum class CapsState { None, Once, Lock }

    enum class LangMode { Chinese, English, Japanese, Korean }

    companion object {
        const val Name = "Text"

        val Layout: List<List<KeyDef>> = listOf(
            listOf(
                AlphabetKey("Q", "1"),
                AlphabetKey("W", "2"),
                AlphabetKey("E", "3"),
                AlphabetKey("R", "4"),
                AlphabetKey("T", "5"),
                AlphabetKey("Y", "6"),
                AlphabetKey("U", "7"),
                AlphabetKey("I", "8"),
                AlphabetKey("O", "9"),
                AlphabetKey("P", "0")
            ),
            listOf(
                AlphabetKey("A", "~"),
                AlphabetKey("S", "@"),
                AlphabetKey("D", "#"),
                AlphabetKey("F", "$"),
                AlphabetKey("G", "%"),
                AlphabetKey("H", "&"),
                AlphabetKey("J", "*"),
                AlphabetKey("K", "("),
                AlphabetKey("L", ")"),
                JpProlongKey()
            ),
            listOf(
                CapsKey(),
                AlphabetKey("Z", "'"),
                AlphabetKey("X", "/"),
                AlphabetKey("C", "-"),
                AlphabetKey("V", "_"),
                AlphabetKey("B", ":"),
                AlphabetKey("N", ";"),
                AlphabetKey("M", "、"),
                BackspaceKey()
            ),
            listOf(
                BottomLeftKey(0.14f),
                CnEnSwitchKey(0.11f),
                JpKanaSwitchKey(0.11f),
                JpKrEmojiKey(0.11f),
                PunctuationAltKey(",", "!", 0.09f, viewId = R.id.button_comma),
                SpaceKey(),
                PunctuationAltKey(".", "?", 0.09f, viewId = R.id.button_period),
                SymbolPanelSwitchKey("符", 0.11f),
                ReturnKey(0.14f)
            )
        )

        private val SubSymbolCommon = mapOf(
            "Q" to "1", "W" to "2", "E" to "3", "R" to "4", "T" to "5",
            "Y" to "6", "U" to "7", "I" to "8", "O" to "9", "P" to "0",
            "A" to "~", "S" to "@", "D" to "#", "F" to "$", "G" to "%",
            "H" to "&", "J" to "*", "K" to "(", "L" to ")",
            "Z" to "'", "X" to "/", "C" to "-", "V" to "_",
            "B" to ":", "N" to ";", "M" to "、"
        )

        private val SubSymbolEnglish = SubSymbolCommon + mapOf(
            "A" to "!",
            "M" to "?",
            "," to "!",
            "." to "?"
        )

        private val SubSymbolChinese = SubSymbolCommon + mapOf(
            "," to "！",
            "." to "？"
        )

        private val SubSymbolJapanese = SubSymbolCommon + mapOf(
            "A" to "!",
            "M" to "?",
            "ー" to "&",
            "," to "!",
            "." to "？"
        )

        private val SubSymbolKorean = mapOf(
            "Q" to "1", "W" to "2", "E" to "3", "R" to "4", "T" to "5",
            "Y" to "6", "U" to "7", "I" to "8", "O" to "9", "P" to "0",
            "A" to "@", "S" to "#", "D" to "₩", "F" to "_", "G" to "&",
            "H" to "-", "J" to "+", "K" to "(", "L" to ")",
            "Z" to "*", "X" to "\"", "C" to "'", "V" to ":",
            "B" to ";", "N" to "!", "M" to "?",
            "," to "!", "." to "?"
        )

        private val KoreanNormal = mapOf(
            "Q" to "ㅂ", "W" to "ㅈ", "E" to "ㄷ", "R" to "ㄱ", "T" to "ㅅ",
            "Y" to "ㅛ", "U" to "ㅕ", "I" to "ㅑ", "O" to "ㅐ", "P" to "ㅔ",
            "A" to "ㅁ", "S" to "ㄴ", "D" to "ㅇ", "F" to "ㄹ", "G" to "ㅎ",
            "H" to "ㅗ", "J" to "ㅓ", "K" to "ㅏ", "L" to "ㅣ",
            "Z" to "ㅋ", "X" to "ㅌ", "C" to "ㅊ", "V" to "ㅍ",
            "B" to "ㅠ", "N" to "ㅜ", "M" to "ㅡ"
        )

        private val KoreanShifted = KoreanNormal + mapOf(
            "Q" to "ㅃ", "W" to "ㅉ", "E" to "ㄸ", "R" to "ㄲ", "T" to "ㅆ",
            "O" to "ㅒ", "P" to "ㅖ"
        )
    }

    val caps: ImageKeyView by lazy { findViewById(R.id.button_caps) }
    val backspace: ImageKeyView by lazy { findViewById(R.id.button_backspace) }
    val bottomLeftKey: TextKeyView by lazy { findViewById(R.id.button_123) }
    val cnEnKey: CnEnKeyView by lazy { findViewById(R.id.button_cn_en) }
    val jpKanaKey: CnEnKeyView by lazy { findViewById(R.id.button_jp_kana) }
    val jpKrEmojiKey: ImageKeyView by lazy { findViewById(R.id.button_jp_kr_emoji) }
    val commaKey: AltTextKeyView by lazy { findViewById(R.id.button_comma) }
    val space: TextKeyView by lazy { findViewById(R.id.button_space) }
    val periodKey: AltTextKeyView by lazy { findViewById(R.id.button_period) }
    val symbolKey: TextKeyView by lazy { findViewById(R.id.button_symbol) }
    val jpProlongKey: AltTextKeyView by lazy { findViewById(R.id.button_jp_prolong) }
    val `return`: ImageKeyView by lazy { findViewById(R.id.button_return) }

    private val spaceSwipeBehavior = AppPrefs.getInstance().keyboard.spaceSwipeBehavior

    @Keep
    private val spaceSwipeBehaviorListener = ManagedPreference.OnChangeListener<SpaceSwipeBehavior> { _, _ ->
        updateSpaceBarLabel()
    }

    private val keepLettersUppercase by AppPrefs.getInstance().keyboard.keepLettersUppercase

    private val altTextKeys: List<AltTextKeyView> by lazy {
        allViews.filterIsInstance(AltTextKeyView::class.java).toList()
    }

    private val altKeyByViewId: Map<Int, AltTextKeyView> by lazy {
        altTextKeys.associateBy { it.existingOrNewId }
    }

    private val letterKeyByChar: Map<Char, KeyView> by lazy {
        buildMap {
            altTextKeys.forEach { kv ->
                val def = kv.def as? KeyDef.Appearance.AltText ?: return@forEach
                if (def.displayText.length == 1 && def.displayText[0].isLetter()) {
                    put(def.displayText[0].lowercaseChar(), kv)
                }
            }
        }
    }

    private val pinyinCorrector = PinyinSmartCorrector()

    private var capsState: CapsState = CapsState.None
    private var langMode: LangMode = LangMode.Chinese
    private var currentIme: InputMethodEntry? = null
    private var isPreeditEmpty: Boolean = true
    private var jpKatakanaActive: Boolean = false
    private var punctuationMapping: Map<String, String> = mapOf()

    private val textSidePadding = AppPrefs.getInstance().keyboard.textKeyboardSidePadding
    private val textSidePaddingLandscape = AppPrefs.getInstance().keyboard.textKeyboardSidePaddingLandscape

    @Keep
    private val textSidePaddingListener = ManagedPreference.OnChangeListener<Int> { _, _ ->
        applyTextSidePadding()
    }

    private fun applyTextSidePadding() {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val paddingDp = if (isLandscape) {
            textSidePaddingLandscape.getValue()
        } else {
            textSidePadding.getValue()
        }.coerceIn(0, if (isLandscape) 160 else 80)
        val paddingPx = dp(paddingDp)
        if (paddingLeft != paddingPx || paddingRight != paddingPx) {
            setPadding(paddingPx, 0, paddingPx, 0)
        }
    }

    init {
        altKeyByViewId // assign unique view ids up front for popup lookup
        spaceSwipeBehavior.registerOnChangeListener(spaceSwipeBehaviorListener)
        textSidePadding.registerOnChangeListener(textSidePaddingListener)
        textSidePaddingLandscape.registerOnChangeListener(textSidePaddingListener)
        applyTextSidePadding()
        updateUiForLangMode()
    }

    private fun detectLangMode(ime: InputMethodEntry): LangMode = when {
        ime.languageCode.startsWith("ja") || ime.uniqueName.contains("anthy", ignoreCase = true) -> LangMode.Japanese
        ime.languageCode.startsWith("ko") || ime.uniqueName.contains("hangul", ignoreCase = true) -> LangMode.Korean
        ime.uniqueName == "keyboard-us" || ime.languageCode.startsWith("en") -> LangMode.English
        else -> LangMode.Chinese
    }

    private fun subSymbolFor(baseKey: String): String {
        val map = when (langMode) {
            LangMode.Chinese -> SubSymbolChinese
            LangMode.English -> SubSymbolEnglish
            LangMode.Japanese -> SubSymbolJapanese
            LangMode.Korean -> SubSymbolKorean
        }
        return map[baseKey] ?: baseKey
    }

    private fun mainLabelFor(baseKey: String): String {
        return when (baseKey) {
            "," -> when (langMode) {
                LangMode.Chinese -> "，"
                LangMode.Japanese -> "、"
                else -> ","
            }
            "." -> when (langMode) {
                LangMode.Chinese, LangMode.Japanese -> "。"
                else -> "."
            }
            "ー" -> "ー"
            else -> if (baseKey.length == 1 && baseKey[0].isLetter()) {
                when (langMode) {
                    LangMode.Korean -> {
                        val map = if (capsState == CapsState.None) KoreanNormal else KoreanShifted
                        map[baseKey] ?: baseKey
                    }
                    LangMode.Chinese -> baseKey.uppercase()
                    LangMode.Japanese -> if (capsState == CapsState.None) baseKey.lowercase() else baseKey.uppercase()
                    LangMode.English -> when {
                        capsState != CapsState.None -> baseKey.uppercase()
                        keepLettersUppercase -> baseKey.uppercase()
                        else -> baseKey.lowercase()
                    }
                }
            } else {
                punctuationMapping.getOrDefault(baseKey, baseKey)
            }
        }
    }

    override fun onAction(action: KeyAction, source: KeyActionListener.Source) {
        var transformed = action
        when (action) {
            is KeyAction.BottomLeftSwitchAction -> {
                transformed = when {
                    langMode == LangMode.Chinese && !isPreeditEmpty -> {
                        pinyinCorrector.reset()
                        KeyAction.FcitxKeyAction("'")
                    }
                    langMode == LangMode.Japanese || langMode == LangMode.Korean ->
                        KeyAction.PickerSwitchAction(org.fcitx.fcitx5.android.input.picker.PickerWindow.Key.Symbol)
                    else -> KeyAction.LayoutSwitchAction(NumberKeyboard.Name)
                }
            }
            is KeyAction.SubSymbolAction -> {
                transformed = KeyAction.CommitAction(subSymbolFor(action.baseKey))
            }
            is KeyAction.FcitxKeyAction -> when (source) {
                KeyActionListener.Source.Keyboard -> {
                    val isSingleLetter = action.act.length == 1 && action.act[0].isLetter()
                    if (isSingleLetter && langMode == LangMode.Chinese && capsState != CapsState.None) {
                        transformed = KeyAction.CommitAction(action.act.uppercase())
                        if (capsState == CapsState.Once) {
                            resetCapsState()
                        }
                    } else {
                        when (capsState) {
                            CapsState.None -> {
                                if (isSingleLetter && langMode == LangMode.Chinese) {
                                    val rawCh = action.act[0].lowercaseChar()
                                    val kv = letterKeyByChar[rawCh]
                                    val relX = if (kv != null && kv.width > 0) kv.lastTouchX / kv.width else 0.5f
                                    val relY = if (kv != null && kv.height > 0) kv.lastTouchY / kv.height else 0.5f
                                    when (val decision = pinyinCorrector.processKey(rawCh, SystemClock.uptimeMillis(), relX, relY)) {
                                        is PinyinSmartCorrector.Decision.Drop -> return
                                        is PinyinSmartCorrector.Decision.Send -> {
                                            val chStr = decision.ch.toString()
                                            transformed = action.copy(
                                                act = chStr,
                                                code = ScancodeMapping.charToScancode(decision.ch)
                                            )
                                        }
                                        is PinyinSmartCorrector.Decision.Transpose -> {
                                            transformed = KeyAction.TransposeLastKeyAction(
                                                decision.first.toString(),
                                                decision.second.toString()
                                            )
                                        }
                                    }
                                } else {
                                    transformed = action.copy(act = action.act.lowercase())
                                }
                            }
                            CapsState.Once -> {
                                transformed = action.copy(
                                    act = action.act.uppercase(),
                                    states = KeyStates(KeyState.Virtual, KeyState.Shift)
                                )
                                resetCapsState()
                            }
                            CapsState.Lock -> {
                                transformed = action.copy(
                                    act = action.act.uppercase(),
                                    states = KeyStates(KeyState.Virtual, KeyState.CapsLock)
                                )
                            }
                        }
                    }
                }
                KeyActionListener.Source.Popup -> {
                    if (capsState == CapsState.Once) {
                        resetCapsState()
                    }
                    transformed = KeyAction.CommitAction(action.act)
                }
            }
            is KeyAction.ToggleCnEnAction -> {
                if (langMode == LangMode.Japanese) {
                    transformed = KeyAction.ToggleJpKanaAction
                }
            }
            is KeyAction.SymAction -> {
                when (action.sym.sym) {
                    FcitxKeyMapping.FcitxKey_BackSpace -> pinyinCorrector.onBackspace()
                    FcitxKeyMapping.FcitxKey_space,
                    FcitxKeyMapping.FcitxKey_Return -> pinyinCorrector.reset()
                }
            }
            is KeyAction.CommitAction,
            is KeyAction.ClearAllTextAction -> pinyinCorrector.reset()
            is KeyAction.CapsAction -> switchCapsState(action.lock)
            else -> {}
        }
        super.onAction(transformed, source)
    }

    override fun onAttach() {
        super.onAttach()
        pinyinCorrector.reset()
        capsState = CapsState.None
        updateCapsButtonIcon()
        applyTextSidePadding()
        updateUiForLangMode()
    }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        `return`.img.imageResource = returnDrawable
    }

    override fun onPunctuationUpdate(mapping: Map<String, String>) {
        punctuationMapping = mapping
        updateUiForLangMode()
    }

    override fun onPreeditEmptyStateUpdate(empty: Boolean) {
        if (empty) {
            pinyinCorrector.reset()
        }
        if (isPreeditEmpty == empty) return
        isPreeditEmpty = empty
        updateBottomLeftKey()
    }

    override fun onStatusAreaUpdate(actions: Array<Action>) {
        if (actions.none { it.name == "anthy-input-mode" }) return
        val katakana = CommonKeyActionListener.isAnthyKatakanaMode(actions)
        if (jpKatakanaActive != katakana) {
            jpKatakanaActive = katakana
            updateJpKanaKeyLabels()
        }
    }

    private fun updateJpKanaKeyLabels() {
        if (jpKatakanaActive) {
            jpKanaKey.setLabels("ア", "あ")
        } else {
            jpKanaKey.setLabels("あ", "ア")
        }
    }

    override fun onInputMethodUpdate(ime: InputMethodEntry) {
        pinyinCorrector.reset()
        currentIme = ime
        langMode = detectLangMode(ime)
        if (capsState != CapsState.None) {
            capsState = CapsState.None
            updateCapsButtonIcon()
        }
        updateUiForLangMode()
    }

    override fun onPopupAction(action: PopupAction) {
        val altView = altKeyByViewId[action.viewId]
        val altDef = altView?.def as? KeyDef.Appearance.AltText
        val newAction = when (action) {
            is PopupAction.PreviewAction -> {
                if (altDef != null) action.copy(content = mainLabelFor(altDef.displayText))
                else action
            }
            is PopupAction.PreviewUpdateAction -> {
                if (altDef != null) {
                    val isAltTriggered = action.content == altDef.altText
                    val text = if (isAltTriggered) {
                        subSymbolFor(altDef.displayText)
                    } else {
                        mainLabelFor(altDef.displayText)
                    }
                    action.copy(content = text)
                } else action
            }
            is PopupAction.ShowKeyboardAction -> {
                if (altDef != null) {
                    val base = altDef.displayText
                    if (base.length == 1 && base[0].isLetter()) {
                        val sub = subSymbolFor(base)
                        val items = arrayOf(sub, base.lowercase(), base.uppercase())
                        action.copy(keyboard = KeyDef.Popup.Keyboard.Explicit(items))
                    } else if (base == "," || base == ".") {
                        val sub = subSymbolFor(base)
                        val main = mainLabelFor(base)
                        action.copy(keyboard = KeyDef.Popup.Keyboard.Explicit(arrayOf(sub, main)))
                    } else action
                } else action
            }
            else -> action
        }
        super.onPopupAction(newAction)
    }

    private fun switchCapsState(lock: Boolean = false) {
        capsState =
            if (lock) {
                when (capsState) {
                    CapsState.Lock -> CapsState.None
                    else -> CapsState.Lock
                }
            } else {
                when (capsState) {
                    CapsState.None -> CapsState.Once
                    CapsState.Once -> CapsState.Lock
                    CapsState.Lock -> CapsState.None
                }
            }
        updateCapsButtonIcon()
        updateAlphabetKeys()
    }

    private fun resetCapsState() {
        if (capsState == CapsState.None) return
        capsState = CapsState.None
        updateCapsButtonIcon()
        updateAlphabetKeys()
    }

    private fun updateCapsButtonIcon() {
        caps.img.apply {
            imageResource = when (capsState) {
                CapsState.None -> R.drawable.ic_capslock_none
                CapsState.Once -> R.drawable.ic_capslock_once
                CapsState.Lock -> R.drawable.ic_capslock_lock
            }
        }
    }

    private fun updateBottomLeftKey() {
        bottomLeftKey.mainText.text = when {
            langMode == LangMode.Chinese && !isPreeditEmpty -> "'"
            langMode == LangMode.Japanese || langMode == LangMode.Korean -> "?123"
            else -> "123"
        }
    }

    private fun updateSpaceBarLabel() {
        val ime = currentIme
        val shortLabel = when (langMode) {
            LangMode.Chinese -> "中文"
            LangMode.English -> "English"
            LangMode.Japanese -> "日本語"
            LangMode.Korean -> "한국어"
        }
        space.mainText.text = if (spaceSwipeBehavior.getValue() == SpaceSwipeBehavior.SwitchLanguage) {
            "◂   $shortLabel   ▸"
        } else {
            ime?.let {
                buildString {
                    append(it.displayName)
                    it.subMode.run { label.ifEmpty { name.ifEmpty { null } } }?.let { m -> append(" ($m)") }
                }
            } ?: shortLabel
        }
    }

    private fun updateAlphabetKeys() {
        val isCapsActive = capsState != CapsState.None
        val letterSizeDp = if (isCapsActive) 23.5f else 19f
        val letterSizePx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            letterSizeDp,
            resources.displayMetrics
        )
        altTextKeys.forEach {
            val def = it.def as? KeyDef.Appearance.AltText ?: return@forEach
            val base = def.displayText
            if (base == "ー") return@forEach
            it.mainText.text = mainLabelFor(base)
            it.altText.text = subSymbolFor(base)
            if (base.length == 1 && base[0].isLetter()) {
                if (kotlin.math.abs(it.mainText.textSize - letterSizePx) > 0.5f) {
                    it.mainText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, letterSizeDp)
                }
            }
        }
    }

    private fun updateUiForLangMode() {
        val isJpKr = langMode == LangMode.Japanese || langMode == LangMode.Korean
        val showJpProlong = langMode == LangMode.Japanese
        val showCnEn = !isJpKr
        val showSymbol = !isJpKr
        val showJpKana = langMode == LangMode.Japanese
        val showJpKrEmoji = langMode == LangMode.Korean
        jpProlongKey.apply {
            visibility = if (showJpProlong) View.VISIBLE else View.GONE
            isEnabled = showJpProlong
        }
        cnEnKey.apply {
            visibility = if (showCnEn) View.VISIBLE else View.GONE
            isEnabled = showCnEn
        }
        symbolKey.apply {
            visibility = if (showSymbol) View.VISIBLE else View.GONE
            isEnabled = showSymbol
        }
        jpKanaKey.apply {
            visibility = if (showJpKana) View.VISIBLE else View.GONE
            isEnabled = showJpKana
        }
        jpKrEmojiKey.apply {
            visibility = if (showJpKrEmoji) View.VISIBLE else View.GONE
            isEnabled = showJpKrEmoji
        }
        if (!isJpKr) {
            cnEnKey.setEnglishActive(langMode == LangMode.English)
        }
        if (langMode == LangMode.Japanese) {
            updateJpKanaKeyLabels()
        }
        updateBottomLeftKey()
        updateSpaceBarLabel()
        updateAlphabetKeys()
    }
}
