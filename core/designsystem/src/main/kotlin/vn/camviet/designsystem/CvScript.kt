package vn.camviet.designsystem

/**
 * Script detection for mixed Khmer / Vietnamese text (DESIGN_SYSTEM.md §2.3).
 * Pure Kotlin, no Android dependency.
 */
enum class CvScript { Khmer, Latin }

data class CvScriptRun(val script: CvScript, val start: Int, val end: Int)

object CvScripts {
    /** Khmer (U+1780–U+17FF) and Khmer Symbols (U+19E0–U+19FF). */
    fun isKhmer(c: Char): Boolean = c in 'ក'..'៿' || c in '᧠'..'᧿'

    /**
     * Characters that belong to whatever script surrounds them: spaces, punctuation, digits,
     * ZWSP/ZWNJ/ZWJ (Khmer uses U+200B as an invisible word break).
     */
    fun isNeutral(c: Char): Boolean =
        c.isWhitespace() || c in '​'..'‍' || c == ' ' ||
            (!c.isLetter() && !isKhmer(c) && Character.getType(c) != Character.NON_SPACING_MARK.toInt())

    fun containsKhmer(text: CharSequence): Boolean = text.any(::isKhmer)

    /**
     * Splits [text] into runs of one script. Neutral characters join the preceding run
     * (or the following one at the start), so a Khmer run keeps its spaces and punctuation.
     */
    fun runs(text: CharSequence): List<CvScriptRun> {
        if (text.isEmpty()) return emptyList()
        val out = ArrayList<CvScriptRun>()
        var current: CvScript? = null
        var start = 0
        for (i in text.indices) {
            val c = text[i]
            if (isNeutral(c)) continue
            val s = if (isKhmer(c)) CvScript.Khmer else CvScript.Latin
            if (current == null) {
                current = s
            } else if (s != current) {
                out += CvScriptRun(current, start, i)
                current = s
                start = i
            }
        }
        out += CvScriptRun(current ?: CvScript.Latin, start, text.length)
        return out
    }
}
