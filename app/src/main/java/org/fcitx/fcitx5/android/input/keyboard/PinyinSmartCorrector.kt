/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

/**
 * Pure-local, zero-latency Mandarin Pinyin smart typo corrector for two-thumb mobile typing:
 * 1. Anti-duplicate & micro-bounce filter (e.g. "niihao" -> "nihao", "sshi" -> "shi")
 * 2. Two-thumb transposition auto-fix (e.g. "nhiao" -> "nihao", "xain" -> "xian", "zhnog" -> "zhong")
 * 3. Pinyin-aware edge touch gravity (e.g. edge-hit "wi" -> "wo", "no" -> "ni", "zhy" -> "zhu")
 * 4. Accidental simultaneous stray-key graze drop (< 48ms impossible extra letter)
 */
class PinyinSmartCorrector {

    sealed interface Decision {
        data class Send(val ch: Char) : Decision
        data object Drop : Decision
        data class Transpose(val first: Char, val second: Char) : Decision
    }

    private data class Neighbors(
        val left: Char? = null,
        val right: Char? = null,
        val up: Char? = null,
        val down: Char? = null
    )

    private val buffer = StringBuilder(32)
    private var lastChar: Char = '\u0000'
    private var lastTimeMs: Long = 0L
    private var lastWasTransposed: Boolean = false

    fun reset() {
        buffer.setLength(0)
        lastChar = '\u0000'
        lastTimeMs = 0L
        lastWasTransposed = false
    }

    fun onBackspace() {
        if (buffer.isNotEmpty()) {
            buffer.deleteCharAt(buffer.length - 1)
        }
        lastChar = buffer.lastOrNull() ?: '\u0000'
        lastWasTransposed = false
    }

    fun processKey(
        rawChar: Char,
        nowMs: Long,
        relX: Float,
        relY: Float
    ): Decision {
        val ch = rawChar.lowercaseChar()
        if (ch !in 'a'..'z') return Decision.Send(rawChar)

        val deltaMs = if (lastTimeMs > 0L) nowMs - lastTimeMs else Long.MAX_VALUE

        // 1. Anti-duplicate / micro-bounce filter
        if (ch == lastChar && buffer.isNotEmpty()) {
            if (ch in IMPOSSIBLE_DOUBLE && deltaMs < 200L) {
                return Decision.Drop
            }
            if (deltaMs < 85L) {
                return Decision.Drop
            }
        }

        val candidate = buffer.toString() + ch
        if (isValidPinyinSequence(candidate)) {
            appendAccepted(ch, nowMs, transposed = false)
            return Decision.Send(ch)
        }

        // 2. Two-thumb transposition auto-fix (e.g., xai -> xia, nhi -> nih, zhogn -> zhong, shiu -> shui, niah -> niha)
        if (buffer.isNotEmpty() && deltaMs <= 180L && !lastWasTransposed) {
            val prev = buffer[buffer.length - 1]
            if (prev != ch) {
                val prefixLen = buffer.length - 1
                val prefix = buffer.substring(0, prefixLen)
                // Do not turn vowel+consonant into a fresh syllable after a bare consonant initial (e.g. zhn+o+g -> zhngo)
                val validConsonantPull = !(prev in VOWELS && ch !in VOWELS && !endsWithFullSyllable(prefix))
                if (validConsonantPull) {
                    val swapped = prefix + ch + prev
                    val forbidStandaloneAt = if (ch in VOWELS && prev !in VOWELS) prefixLen else -1
                    if (isValidPinyinSequence(swapped, forbidStandaloneVowelAt = forbidStandaloneAt)) {
                        buffer.setCharAt(prefixLen, ch)
                        buffer.append(prev)
                        lastChar = prev
                        lastTimeMs = nowMs
                        lastWasTransposed = true
                        return Decision.Transpose(ch, prev)
                    }
                }
            }
        }

        // 3. Pinyin-aware edge touch gravity (snap impossible edge tap to phonotactically valid neighbor)
        val snapped = findDirectionalNeighbor(ch, relX, relY) { nb ->
            isValidPinyinSequence(buffer.toString() + nb)
        }
        if (snapped != null) {
            appendAccepted(snapped, nowMs, transposed = false)
            return Decision.Send(snapped)
        }

        // 4. Simultaneous stray-key graze drop (< 48ms impossible extra tap)
        if (buffer.isNotEmpty() && deltaMs < 48L) {
            return Decision.Drop
        }

        // Let libime's native QWERTY correction / mixed English handle deliberate input
        appendAccepted(ch, nowMs, transposed = false)
        return Decision.Send(ch)
    }

    private fun appendAccepted(ch: Char, nowMs: Long, transposed: Boolean) {
        if (buffer.length >= 28) {
            buffer.delete(0, buffer.length - 16)
        }
        buffer.append(ch)
        lastChar = ch
        lastTimeMs = nowMs
        lastWasTransposed = transposed
    }

    private fun findDirectionalNeighbor(
        ch: Char,
        relX: Float,
        relY: Float,
        predicate: (Char) -> Boolean
    ): Char? {
        val nb = QWERTY_NEIGHBORS[ch] ?: return null
        val candidates = ArrayList<Char>(3)
        if (relX < 0.34f && nb.left != null) candidates.add(nb.left)
        if (relX > 0.66f && nb.right != null) candidates.add(nb.right)
        if (relY < 0.28f && nb.up != null) candidates.add(nb.up)
        if (relY > 0.72f && nb.down != null) candidates.add(nb.down)
        for (c in candidates) {
            if (predicate(c)) return c
        }
        return null
    }

    companion object {
        // Letters that can NEVER appear twice consecutively in Mandarin Pinyin (even in 简拼 initials)
        private val IMPOSSIBLE_DOUBLE = setOf('i', 'u', 'v')

        private val VOWELS = setOf('a', 'e', 'i', 'o', 'u', 'v')

        private val INITIALS = setOf(
            "b", "p", "m", "f", "d", "t", "n", "l",
            "g", "k", "h", "j", "q", "x",
            "zh", "ch", "sh", "r", "z", "c", "s", "y", "w"
        )

        private val QWERTY_NEIGHBORS: Map<Char, Neighbors> = mapOf(
            'q' to Neighbors(right = 'w', down = 'a'),
            'w' to Neighbors(left = 'q', right = 'e', down = 's'),
            'e' to Neighbors(left = 'w', right = 'r', down = 'd'),
            'r' to Neighbors(left = 'e', right = 't', down = 'f'),
            't' to Neighbors(left = 'r', right = 'y', down = 'g'),
            'y' to Neighbors(left = 't', right = 'u', down = 'h'),
            'u' to Neighbors(left = 'y', right = 'i', down = 'j'),
            'i' to Neighbors(left = 'u', right = 'o', down = 'k'),
            'o' to Neighbors(left = 'i', right = 'p', down = 'l'),
            'p' to Neighbors(left = 'o', down = 'l'),
            'a' to Neighbors(right = 's', up = 'q', down = 'z'),
            's' to Neighbors(left = 'a', right = 'd', up = 'w', down = 'x'),
            'd' to Neighbors(left = 's', right = 'f', up = 'e', down = 'c'),
            'f' to Neighbors(left = 'd', right = 'g', up = 'r', down = 'v'),
            'g' to Neighbors(left = 'f', right = 'h', up = 't', down = 'b'),
            'h' to Neighbors(left = 'g', right = 'j', up = 'y', down = 'n'),
            'j' to Neighbors(left = 'h', right = 'k', up = 'u', down = 'm'),
            'k' to Neighbors(left = 'j', right = 'l', up = 'i', down = 'm'),
            'l' to Neighbors(left = 'k', up = 'o'),
            'z' to Neighbors(right = 'x', up = 'a'),
            'x' to Neighbors(left = 'z', right = 'c', up = 's'),
            'c' to Neighbors(left = 'x', right = 'v', up = 'd'),
            'v' to Neighbors(left = 'c', right = 'b', up = 'f'),
            'b' to Neighbors(left = 'v', right = 'n', up = 'g'),
            'n' to Neighbors(left = 'b', right = 'm', up = 'h'),
            'm' to Neighbors(left = 'n', up = 'j')
        )

        private val SYLLABLES: Set<String> = setOf(
            "a", "ai", "an", "ang", "ao",
            "ba", "bai", "ban", "bang", "bao", "bei", "ben", "beng", "bi", "bian", "biao", "bie", "bin", "bing", "bo", "bu",
            "ca", "cai", "can", "cang", "cao", "ce", "cei", "cen", "ceng", "cha", "chai", "chan", "chang", "chao", "che", "chen", "cheng", "chi", "chong", "chou", "chu", "chua", "chuai", "chuan", "chuang", "chui", "chun", "chuo", "ci", "cong", "cou", "cu", "cuan", "cui", "cun", "cuo",
            "da", "dai", "dan", "dang", "dao", "de", "dei", "den", "deng", "di", "dia", "dian", "diao", "die", "ding", "diu", "dong", "dou", "du", "duan", "dui", "dun", "duo",
            "e", "ei", "en", "eng", "er",
            "fa", "fan", "fang", "fei", "fen", "feng", "fo", "fou", "fu",
            "ga", "gai", "gan", "gang", "gao", "ge", "gei", "gen", "geng", "gong", "gou", "gu", "gua", "guai", "guan", "guang", "gui", "gun", "guo",
            "ha", "hai", "han", "hang", "hao", "he", "hei", "hen", "heng", "hong", "hou", "hu", "hua", "huai", "huan", "huang", "hui", "hun", "huo",
            "ji", "jia", "jian", "jiang", "jiao", "jie", "jin", "jing", "jiong", "jiu", "ju", "juan", "jue", "jun",
            "ka", "kai", "kan", "kang", "kao", "ke", "kei", "ken", "keng", "kong", "kou", "ku", "kua", "kuai", "kuan", "kuang", "kui", "kun", "kuo",
            "la", "lai", "lan", "lang", "lao", "le", "lei", "leng", "li", "lia", "lian", "liang", "liao", "lie", "lin", "ling", "liu", "lo", "long", "lou", "lu", "luan", "lun", "luo", "lv", "lve",
            "ma", "mai", "man", "mang", "mao", "me", "mei", "men", "meng", "mi", "mian", "miao", "mie", "min", "ming", "miu", "mo", "mou", "mu",
            "na", "nai", "nan", "nang", "nao", "ne", "nei", "nen", "neng", "ni", "nian", "niang", "niao", "nie", "nin", "ning", "niu", "nong", "nou", "nu", "nuan", "nun", "nuo", "nv", "nve",
            "o", "ou",
            "pa", "pai", "pan", "pang", "pao", "pei", "pen", "peng", "pi", "pian", "piao", "pie", "pin", "ping", "po", "pou", "pu",
            "qi", "qia", "qian", "qiang", "qiao", "qie", "qin", "qing", "qiong", "qiu", "qu", "quan", "que", "qun",
            "ran", "rang", "rao", "re", "ren", "reng", "ri", "rong", "rou", "ru", "rua", "ruan", "rui", "run", "ruo",
            "sa", "sai", "san", "sang", "sao", "se", "sei", "sen", "seng", "sha", "shai", "shan", "shang", "shao", "she", "shei", "shen", "sheng", "shi", "shou", "shu", "shua", "shuai", "shuan", "shuang", "shui", "shun", "shuo", "si", "song", "sou", "su", "suan", "sui", "sun", "suo",
            "ta", "tai", "tan", "tang", "tao", "te", "tei", "teng", "ti", "tian", "tiao", "tie", "ting", "tong", "tou", "tu", "tuan", "tui", "tun", "tuo",
            "wa", "wai", "wan", "wang", "wei", "wen", "weng", "wo", "wu",
            "xi", "xia", "xian", "xiang", "xiao", "xie", "xin", "xing", "xiong", "xiu", "xu", "xuan", "xue", "xun",
            "ya", "yan", "yang", "yao", "ye", "yi", "yin", "ying", "yo", "yong", "you", "yu", "yuan", "yue", "yun",
            "za", "zai", "zan", "zang", "zao", "ze", "zei", "zen", "zeng", "zha", "zhai", "zhan", "zhang", "zhao", "zhe", "zhei", "zhen", "zheng", "zhi", "zhong", "zhou", "zhu", "zhua", "zhuai", "zhuan", "zhuang", "zhui", "zhun", "zhuo", "zi", "zong", "zou", "zu", "zuan", "zui", "zun", "zuo"
        )

        private val PREFIXES: Set<String> = buildSet {
            for (s in SYLLABLES) {
                for (len in 1..s.length) {
                    add(s.substring(0, len))
                }
            }
        }

        fun endsWithFullSyllable(seq: String): Boolean {
            if (seq.isEmpty()) return true
            val n = seq.length
            val dpFull = BooleanArray(n + 1)
            val dpInit = BooleanArray(n + 1)
            dpFull[0] = true
            for (i in 0 until n) {
                if (!dpFull[i] && !dpInit[i]) continue
                if (seq[i] == 'i' || seq[i] == 'u' || seq[i] == 'v') continue
                if (seq[i] in VOWELS && !dpFull[i]) continue
                val maxEnd = minOf(n, i + 6)
                for (end in (i + 1)..maxEnd) {
                    val sub = seq.substring(i, end)
                    if (sub in SYLLABLES) {
                        dpFull[end] = true
                    } else if (sub in INITIALS) {
                        dpInit[end] = true
                    }
                }
            }
            return dpFull[n]
        }

        /**
         * Validates whether [seq] can be segmented into Mandarin Pinyin syllables / 简拼 initials
         * plus a valid trailing prefix.
         * Key rule: a standalone vowel segment (a/e/o) cannot start immediately after an incomplete
         * consonant initial (so "wi", "no", "jo", "xa" are cleanly flagged as invalid!).
         */
        fun isValidPinyinSequence(seq: String, forbidStandaloneVowelAt: Int = -1): Boolean {
            if (seq.isEmpty()) return true
            val n = seq.length
            // dpFull[i]: seq[0 until i] ends with a complete syllable (can be followed by any syllable incl. a/e/o)
            // dpInit[i]: seq[0 until i] ends with an incomplete initial (can only be followed by consonant-initial segment)
            val dpFull = BooleanArray(n + 1)
            val dpInit = BooleanArray(n + 1)
            dpFull[0] = true

            for (i in 0 until n) {
                if (!dpFull[i] && !dpInit[i]) continue
                val startsWithVowel = seq[i] in VOWELS
                // i, u, v can never start a Mandarin Pinyin syllable
                if (seq[i] == 'i' || seq[i] == 'u' || seq[i] == 'v') continue
                // Standalone vowel syllable (a/e/o) cannot follow a bare consonant initial
                if (startsWithVowel && (!dpFull[i] || i == forbidStandaloneVowelAt)) continue

                val maxEnd = minOf(n, i + 6)
                for (end in (i + 1)..maxEnd) {
                    val sub = seq.substring(i, end)
                    if (end == n) {
                        if (sub in PREFIXES) return true
                    } else {
                        if (sub in SYLLABLES) {
                            dpFull[end] = true
                        } else if (sub in INITIALS) {
                            dpInit[end] = true
                        }
                    }
                }
            }
            return false
        }
    }
}
