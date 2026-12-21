/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class PinyinSmartCorrectorTest {

    private fun simulate(
        input: String,
        stepMs: Long = 100L,
        relX: Float = 0.5f,
        relY: Float = 0.5f
    ): String {
        val corrector = PinyinSmartCorrector()
        val out = StringBuilder()
        var now = 1000L
        for (ch in input) {
            when (val d = corrector.processKey(ch, now, relX, relY)) {
                is PinyinSmartCorrector.Decision.Send -> out.append(d.ch)
                is PinyinSmartCorrector.Decision.Drop -> {}
                is PinyinSmartCorrector.Decision.Transpose -> {
                    if (out.isNotEmpty()) out.deleteCharAt(out.length - 1)
                    out.append(d.first).append(d.second)
                }
            }
            now += stepMs
        }
        return out.toString()
    }

    @Test
    fun `transposes two-thumb swaps without corrupting xain or nixain`() {
        assertEquals("nihao", simulate("nhiao", stepMs = 100L))
        assertEquals("hao", simulate("hoa", stepMs = 100L))
        assertEquals("xian", simulate("xain", stepMs = 100L))
        assertEquals("nixian", simulate("nixain", stepMs = 100L))
        assertEquals("qian", simulate("qain", stepMs = 100L))
        assertEquals("xie", simulate("xei", stepMs = 100L))
        assertEquals("zhong", simulate("zhogn", stepMs = 100L))
        assertEquals("shui", simulate("shiu", stepMs = 100L))
        // Should not corrupt zhnog into bogus 3-segment zhngo
        assertEquals("zhnog", simulate("zhnog", stepMs = 100L))
    }

    @Test
    fun `drops impossible vowel bounce and micro-bounce while preserving jianpin doubles`() {
        assertEquals("nihao", simulate("niihao", stepMs = 120L))
        assertEquals("hui", simulate("huui", stepMs = 120L))
        assertEquals("shi", simulate("sshi", stepMs = 60L))
        assertEquals("hh", simulate("hh", stepMs = 140L))
        assertEquals("bb", simulate("bb", stepMs = 140L))
        assertEquals("mm", simulate("mm", stepMs = 140L))
        assertEquals("xx", simulate("xx", stepMs = 140L))
    }

    @Test
    fun `snaps edge hit to phonotactically valid neighbor`() {
        val c = PinyinSmartCorrector()
        assertEquals(PinyinSmartCorrector.Decision.Send('w'), c.processKey('w', 1000L, 0.5f, 0.5f))
        assertEquals(PinyinSmartCorrector.Decision.Send('o'), c.processKey('i', 1200L, 0.85f, 0.5f))
    }

    @Test
    fun `drops stray graze under 48ms`() {
        val c = PinyinSmartCorrector()
        assertEquals(PinyinSmartCorrector.Decision.Send('w'), c.processKey('w', 1000L, 0.5f, 0.5f))
        assertEquals(PinyinSmartCorrector.Decision.Drop, c.processKey('i', 1030L, 0.5f, 0.5f))
    }
}
