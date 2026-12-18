/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceEnum

enum class SpaceSwipeBehavior(override val stringRes: Int) : ManagedPreferenceEnum {
    SwitchLanguage(R.string.space_swipe_switch_language),
    MoveCursor(R.string.space_swipe_move_cursor),
    Disabled(R.string.disabled);
}
