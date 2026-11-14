package com.javavisual.lesson.engine

/**
 * How two outputs are compared (ARCHITECTURE section 7.4). Trailing spaces and tabs on a
 * line and empty lines at the end do not count. Everything else is exact: leading spaces,
 * inner spaces, case and empty lines at the start.
 */
object Normalize {
    /** [text] without trailing spaces and tabs on each line and without empty lines at the end. */
    fun output(text: String): String = lines(text).joinToString("\n")

    /** The lines of [output]: each without trailing spaces and tabs, and no empty lines at the end. */
    fun lines(text: String): List<String> {
        val lines = text.split('\n').map { it.trimEnd(' ', '\t') }
        var end = lines.size
        while (end > 0 && lines[end - 1].isEmpty()) end--
        return lines.subList(0, end)
    }

    /** True when the two outputs count as equal. [strict] compares them as they are. */
    fun same(expected: String, actual: String, strict: Boolean = false): Boolean =
        if (strict) expected == actual else output(expected) == output(actual)

    /**
     * A single value typed by the learner against the displayed value: blanks around it do
     * not count, and the quotes around a string or a char may be left out.
     */
    fun sameValue(expected: String, typed: String): Boolean {
        val want = expected.trim()
        val got = typed.trim()
        return got == want || unquoted(got) == unquoted(want)
    }

    private fun unquoted(text: String): String {
        if (text.length >= 2) {
            val first = text.first()
            if ((first == '"' || first == '\'') && text.last() == first) return text.substring(1, text.length - 1)
        }
        return text
    }
}
