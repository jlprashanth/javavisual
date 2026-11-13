package com.javavisual.app.ui.editor

import com.javavisual.trace.EditorProfile

/** One change to a text: the characters from [from] to [to] (exclusive) become [text]. */
internal data class Replacement(val from: Int, val to: Int, val text: String)

/**
 * What typing does to indentation (ARCHITECTURE section 12). Nothing here knows Java:
 * the indent unit and the block characters come from the language's [EditorProfile].
 */
internal object Indent {
    const val ENTER = "\n"
    const val TAB = "\t"

    /** True for the keys that do more than insert themselves. */
    fun isSpecial(typed: String, profile: EditorProfile): Boolean =
        typed == ENTER || typed == TAB || typed == profile.blockClose.toString()

    /**
     * The change made when [typed] replaces the selection [start] to [end] of [text].
     * Enter keeps the line's indentation, and adds one level after a block opener.
     * Tab is one indent unit. A block closer on a blank line first moves left one level.
     */
    fun typed(text: String, start: Int, end: Int, typed: String, profile: EditorProfile): Replacement = when (typed) {
        ENTER -> Replacement(start, end, ENTER + indentAfter(text, start, profile))
        TAB -> Replacement(start, end, profile.indentUnit)
        profile.blockClose.toString() -> Replacement(start - outdent(text, start, end, profile), end, typed)
        else -> Replacement(start, end, typed)
    }

    /** The indentation of a line started by pressing Enter at [cursor]. */
    fun indentAfter(text: String, cursor: Int, profile: EditorProfile): String {
        val before = text.substring(lineStart(text, cursor), cursor)
        val leading = before.takeWhile(::isBlank)
        val opens = before.trimEnd(' ', '\t').endsWith(profile.blockOpen)
        return if (opens) leading + profile.indentUnit else leading
    }

    /**
     * How many characters in front of [start] a block closer typed there takes away:
     * one indent unit, when the line holds nothing but blanks once the selection is gone.
     */
    fun outdent(text: String, start: Int, end: Int, profile: EditorProfile): Int {
        val before = text.substring(lineStart(text, start), start)
        val after = text.substring(end, lineEnd(text, end))
        if (!before.all(::isBlank) || !after.all(::isBlank)) return 0
        val unit = profile.indentUnit
        return when {
            unit.isNotEmpty() && before.endsWith(unit) -> unit.length
            before.endsWith(TAB) -> 1
            // Fewer blanks than one level: take what is there.
            else -> minOf(before.length - before.trimEnd(' ').length, unit.length)
        }
    }

    /** Offset of the first character of the line that holds [offset]. */
    fun lineStart(text: String, offset: Int): Int = if (offset <= 0) 0 else text.lastIndexOf('\n', offset - 1) + 1

    /** Offset of the line break that ends the line holding [offset], or the end of the text. */
    fun lineEnd(text: String, offset: Int): Int = text.indexOf('\n', offset).let { if (it < 0) text.length else it }

    private fun isBlank(c: Char): Boolean = c == ' ' || c == '\t'
}
