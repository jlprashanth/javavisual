package com.javavisual.lesson.engine

import com.javavisual.trace.Event
import com.javavisual.trace.Trace

/** The first place where an actual output differs from the expected one. */
data class Difference(
    /** From 1. */
    val line: Int,
    /** From 1. */
    val column: Int,
    /** The expected character; `'\n'` when the expected line ends here; null when the expected output ends here. */
    val expected: Char?,
    /** The actual character; `'\n'` when the actual line ends here; null when the actual output ends here. */
    val actual: Char?,
    /** Where that place is in the actual output as it was printed. Equal to its length when it ended. */
    val actualOffset: Int,
)

/** Finds where a run first goes a different way than the expected output. */
object Divergence {
    /**
     * The first difference between the two outputs, or null when they count as equal.
     * Unless [strict], blanks at the end of a line and empty lines at the end are no
     * difference, exactly as in [Normalize].
     */
    fun firstDifference(expected: String, actual: String, strict: Boolean = false): Difference? =
        if (strict) strictDifference(expected, actual) else looseDifference(expected, actual)

    /**
     * The step to replay for [difference] in the run that printed the actual output.
     * When there is a character at that place: the step that printed it. When the output
     * simply ends there: the last check that came out false, where the run decided to
     * stop, or the last step if there was none.
     */
    fun step(trace: Trace, difference: Difference): Int {
        if (difference.actual != null) {
            val printed = trace.steps.indexOfFirst { it.outLen > difference.actualOffset }
            if (printed >= 0) return printed
        }
        val lastFalse = trace.steps.indexOfLast { (it.event as? Event.Condition)?.result == false }
        return if (lastFalse >= 0) lastFalse else trace.steps.lastIndex
    }

    private fun strictDifference(expected: String, actual: String): Difference? {
        var i = 0
        while (i < expected.length && i < actual.length && expected[i] == actual[i]) i++
        if (i == expected.length && i == actual.length) return null
        val lineStart = expected.lastIndexOf('\n', i - 1) + 1
        return Difference(
            line = expected.substring(0, lineStart).count { it == '\n' } + 1,
            column = i - lineStart + 1,
            expected = expected.getOrNull(i),
            actual = actual.getOrNull(i),
            actualOffset = i,
        )
    }

    private fun looseDifference(expected: String, actual: String): Difference? {
        val wanted = expected.split('\n')
        val got = actual.split('\n')
        val wantedCount = countWithoutBlankEnd(wanted)
        val gotCount = countWithoutBlankEnd(got)
        var lineStart = 0
        for (index in 0 until maxOf(wantedCount, gotCount)) {
            val want = if (index < wantedCount) wanted[index] else null
            val have = if (index < gotCount) got[index] else null
            when {
                // The actual output goes on after the expected one has ended.
                want == null -> return Difference(index + 1, 1, null, have!!.firstOrNull() ?: '\n', lineStart)
                // The actual output has ended.
                have == null -> return Difference(index + 1, 1, want.firstOrNull() ?: '\n', null, actual.length)
                else -> {
                    var i = 0
                    while (i < want.length && i < have.length && want[i] == have[i]) i++
                    if (!blank(want, i) || !blank(have, i)) {
                        val offset = lineStart + i
                        return Difference(
                            line = index + 1,
                            column = i + 1,
                            expected = if (i < want.length) want[i] else '\n',
                            // After the last character of a line comes its line break, or nothing.
                            actual = if (i < have.length) have[i] else if (offset < actual.length) '\n' else null,
                            actualOffset = offset,
                        )
                    }
                    lineStart += have.length + 1
                }
            }
        }
        return null
    }

    /** True when [text] holds only spaces and tabs from [from] on. */
    private fun blank(text: String, from: Int): Boolean {
        for (i in from until text.length) if (text[i] != ' ' && text[i] != '\t') return false
        return true
    }

    private fun countWithoutBlankEnd(lines: List<String>): Int {
        var end = lines.size
        while (end > 0 && blank(lines[end - 1], 0)) end--
        return end
    }
}
