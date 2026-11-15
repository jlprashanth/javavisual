package com.javavisual.lesson

import com.javavisual.lesson.engine.Hints
import com.javavisual.lesson.engine.Normalize
import com.javavisual.trace.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The hint ladder on the example lesson, Day 27. */
class HintsTest {
    private val lesson = TestLessons.example
    private val write = lesson.write
    private val grader = TestLessons.grader

    @Test
    fun hintsOpenAfterThreeFiveAndSevenFailedRuns() {
        assertEquals(listOf(3, 5, 7), Hints.THRESHOLDS)
        assertEquals(listOf(0, 0, 0, 1, 1, 2, 2, 3, 3, 3), (0..9).map(Hints::unlocked))
    }

    @Test
    fun theNumberOfRunsStillNeededCountsDownToTheNextHint() {
        assertEquals(listOf(3, 2, 1, 2, 1, 2, 1), (0..6).map(Hints::runsUntilNext))
        assertNull(Hints.runsUntilNext(7))
        assertNull(Hints.runsUntilNext(40))
    }

    @Test
    fun theTextsAreTheLessonsTwoHintsInOrder() {
        assertEquals(emptyList<String>(), Hints.texts(write, 2))
        assertEquals(write.hints.take(1), Hints.texts(write, 3))
        assertEquals(write.hints.take(1), Hints.texts(write, 4))
        assertEquals(write.hints, Hints.texts(write, 5))
        // Hint 3 is a run, not a third text.
        assertEquals(write.hints, Hints.texts(write, 7))
        assertFalse(Hints.canWatch(6))
        assertTrue(Hints.canWatch(7))
    }

    @Test
    fun hintThreeIsShownOnTheFirstTestTheLearnerFails() {
        // Right for one row, wrong from two rows on: the example test is the first to fail.
        val broken = write.solution.map { it.replace("j <= i", "j <= 1") }
        val report = grader.runTests(lesson, write.mode, broken, write.tests, write.solution)
        val failed = report.results.first { !it.passed }.testId
        assertEquals(failed, Hints.failingTest(write, report).id)
    }

    @Test
    fun withoutAFailedRunHintThreeIsShownOnTheExampleTest() {
        val example = write.tests.single { it.example }
        assertEquals(example, Hints.failingTest(write, null))
        val passed = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
        assertEquals(example, Hints.failingTest(write, passed))
    }

    @Test
    fun hintThreeIsACorrectRunWithTheSourceHidden() {
        for (test in write.tests) {
            val replay = Hints.correctRun(TestLessons.programs, lesson, test)
            assertTrue(test.id, replay.hideSource)
            assertEquals(test.id, 0, replay.stepIndex)
            assertEquals(test.id, write.viz, replay.viz)
            assertEquals(test.id, Outcome.Normal, replay.trace.outcome)
            // It prints what the tests expect for this test.
            val expected = grader.runTests(lesson, write.mode, write.solution, listOf(test), write.solution).results.single().expected
            assertTrue(test.id, Normalize.same(expected, replay.trace.stdout))
        }
    }
}
