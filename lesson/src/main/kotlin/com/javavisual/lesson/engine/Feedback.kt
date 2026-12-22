package com.javavisual.lesson.engine

import com.javavisual.lesson.model.Ask
import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.TestCase
import com.javavisual.trace.Assembled
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec

/** What the learner is told after a wrong answer or a failed run. */
data class Feedback(
    /** One short sentence: what is wrong. */
    val headline: String,
    /** The misconception, when one was identified. */
    val why: String?,
    /** What to show. */
    val replay: Replay?,
    /** Expected against actual, for output mismatches. */
    val diff: OutputDiff?,
    /** Stored with the attempt. */
    val misconceptionId: String?,
)

/** A run to step through, opened on the step where the thinking went wrong. */
data class Replay(val trace: Trace, val stepIndex: Int, val viz: List<VizSpec>, val hideSource: Boolean = false)

/** [line] and [column] (both from 1) of the first place where the two outputs differ. */
data class OutputDiff(val expected: String, val actual: String, val line: Int, val column: Int)

data class TestReport(
    /** Not empty: the program could not run, and there are no results. */
    val rejected: List<Diagnostic>,
    val results: List<TestResult>,
    /** A rejected report: the assembled program the runtime rejected. */
    val rejectedIn: Assembled? = null,
    /** A rejected report: the test it was assembled with. */
    val rejectedTest: TestCase? = null,
    /** The learner's own lines, as they were run (not the test's `given` or `driver`). */
    val code: List<String> = emptyList(),
) {
    val passed: Boolean get() = rejected.isEmpty() && results.all { it.passed }
}

data class TestResult(
    val testId: String,
    val passed: Boolean,
    /** What the reference code prints for this test. */
    val expected: String,
    val actual: String,
    /** The learner's run. */
    val trace: Trace?,
)

/**
 * The sentences the engine itself makes. They describe a position or an event of one run, so
 * they cannot come from a lesson file; every explanation of a misconception does come from
 * a lesson file or from `generic_<language>.json`.
 */
internal object Headlines {
    fun traceCell(row: Int, column: String) = "Row $row, column $column is not right."

    fun predict(ask: Ask) = when (ask.kind) {
        AskKind.OUTPUT -> "That is not what this program prints."
        AskKind.VARIABLE -> "That is not the value of ${ask.name}."
        AskKind.COUNT -> "That is not how many times it runs."
    }

    fun crashed(line: Int) = "The program crashed on line $line."

    fun neverEnds() = "The program did not stop."

    fun stopped() = "The program was stopped before it finished."

    /** `Line 2, position 3: expected "2", but your code ended the line.` */
    fun difference(d: Difference): String {
        val expected = when (d.expected) {
            null -> "expected the output to end"
            '\n' -> "expected the line to end"
            else -> "expected ${quoted(d.expected)}"
        }
        val actual = when (d.actual) {
            null -> "your output ended"
            '\n' -> "your code ended the line"
            else -> "your code printed ${quoted(d.actual)}"
        }
        return "Line ${d.line}, position ${d.column}: $expected, but $actual."
    }

    private fun quoted(c: Char): String = if (c == '\t') "\"\\t\"" else "\"$c\""
}
