package com.javavisual.lesson.engine

import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.model.WritePhase
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunResult

/**
 * The hint ladder of the Write phase (ARCHITECTURE section 6.6). Hints open with failed runs
 * and with nothing else: hint 1 after 3, hint 2 after 5, hint 3 after 7.
 *
 * Hints 1 and 2 are the lesson's two texts. Hint 3 is not text: it is a run of the reference
 * solution on the test the learner is failing, shown with the source hidden.
 */
object Hints {
    /** How many failed runs open hint 1, hint 2 and hint 3. */
    val THRESHOLDS: List<Int> = listOf(3, 5, 7)

    /** How many hints are open after [failedRuns] failed runs: 0 to 3. */
    fun unlocked(failedRuns: Int): Int = THRESHOLDS.count { failedRuns >= it }

    /** How many more failed runs open the next hint. Null when every hint is open. */
    fun runsUntilNext(failedRuns: Int): Int? = THRESHOLDS.firstOrNull { failedRuns < it }?.let { it - failedRuns }

    /** The texts that are open: none, hint 1, or hints 1 and 2. */
    fun texts(write: WritePhase, failedRuns: Int): List<String> = write.hints.take(minOf(unlocked(failedRuns), TEXT_HINTS))

    /** Hint 3, "Watch a correct run", is open. */
    fun canWatch(failedRuns: Int): Boolean = unlocked(failedRuns) > TEXT_HINTS

    /**
     * The test hint 3 is shown on: the first one that fails in [report], the learner's last
     * run. Without such a run it is the example test, the one the problem statement shows.
     */
    fun failingTest(write: WritePhase, report: TestReport?): TestCase {
        val failed = report?.results?.firstOrNull { !it.passed }?.testId
        return write.tests.firstOrNull { it.id == failed } ?: write.tests.firstOrNull { it.example } ?: write.tests.first()
    }

    /**
     * Hint 3: the reference solution run on [test], from its first step, with the lesson's
     * views and the source hidden. The solution's text is never part of what is shown.
     */
    fun correctRun(programs: Programs, lesson: Lesson, test: TestCase): Replay {
        val language = LanguageId(lesson.language)
        val write = lesson.write
        val source = programs.assemble(language, write.mode, write.solution, test).source
        return when (val ran = programs.run(language, source, Programs.REFERENCE_LIMITS, overrides = test.inputs)) {
            is RunResult.Ran -> Replay(ran.trace, 0, write.viz, hideSource = true)
            is RunResult.Rejected -> error("${lesson.id} test ${test.id}: the reference code does not run: ${ran.diagnostics}")
        }
    }

    private const val TEXT_HINTS = 2
}
