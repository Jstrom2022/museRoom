package io.github.muserooms.ui

/** What stands for a person without a photo, as in the phone's contacts. Pure. */
internal object Initials {
    /** The phone's words in place of a name when the caller withholds the number. */
    private val NOBODY = setOf("非通知設定", "非通知", "通知不可能", "公衆電話", "表示圏外", "不明", "No Caller ID", "Unknown", "Unknown Caller", "Private Number")

    /** 山田 花子: 山. Hanako Yamada: HY. Empty for a number or for nobody known. */
    fun of(name: String): String {
        if (name.trim() in NOBODY) return ""
        val words = name.split(' ', '\u3000').filter { it.isNotEmpty() && Character.isLetter(it.codePointAt(0)) }
        val first = words.firstOrNull()?.let(::letter) ?: return ""
        // Two letters only where they are narrow.
        return if (words.size > 1 && narrow(first) && narrow(letter(words.last()))) first + letter(words.last()) else first
    }

    private fun letter(word: String) = String(Character.toChars(word.codePointAt(0))).uppercase()

    // Latin, Greek, and Cyrillic ranges (avoids Character.UnicodeScript which requires API 24).
    private fun narrow(letter: String): Boolean {
        val cp = letter.codePointAt(0)
        return cp in 0x0041..0x024F ||
            cp in 0x0370..0x052F ||
            cp in 0x1E00..0x1FFF ||
            cp in 0x2C60..0x2C7F ||
            cp in 0x2DE0..0x2DFF ||
            cp in 0xA640..0xA69F ||
            cp in 0xA720..0xA7FF ||
            cp in 0xAB30..0xAB6F
    }
}
