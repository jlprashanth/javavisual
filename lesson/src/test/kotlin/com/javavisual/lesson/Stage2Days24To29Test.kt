package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 24 to 29, written for M16: Days 25, 26, 28 and 29 to the specification in CURRICULUM.md,
 * and Days 24 and 27, which were written earlier and are listed again. The validator checks the
 * form and the JDK checks every output; this checks what a person would check by hand.
 */
class Stage2Days24To29Test {
    private val days = (12..17).map { TestLessons.lesson("java-s02-l%02d".format(it)) }

    private fun day(number: Int) = days[number - 24]

    @Test
    fun theHeadsAndWarmUpsAreTheOnesOfTheCurriculum() {
        assertEquals(
            listOf(
                "A loop inside a loop", "Where the line break goes", "Using both counters",
                "The inner limit can be the outer counter", "An inner loop that shrinks", "Two inner loops in one row",
            ),
            days.map { it.title },
        )
        assertEquals((24..29).toList(), days.map { it.day })
        // Day 15, 24, 24, 24, 27, 28 as CURRICULUM says, each with an item no other lesson uses.
        assertEquals(
            listOf(
                "java-s02-l03" to "p3", "java-s02-l12" to "p2", "java-s02-l12" to "p3",
                "java-s02-l12" to "p1", "java-s02-l15" to "p1", "java-s02-l16" to "p1",
            ),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(5, 5, 4, 5, 4, 4), days.map { it.write.tests.size })
        assertEquals(listOf(6, 4, 4, 5, 4, 4), days.map { it.write.mutants.size })
        assertEquals(listOf(1, 1, 1, 1, 1, 1), days.map { it.trace.size })
    }

    /** M16: every lesson of this batch shows the two-counter grid in Watch. */
    @Test
    fun everyWatchSegmentShowsTheTwoCounterGrid() {
        for (lesson in days) {
            for (segment in lesson.watch) {
                assertTrue("${lesson.id} ${segment.id}", segment.viz.any { it is VizSpec.CounterGrid })
            }
        }
    }

    @Test
    fun theWatchSegmentsPrintWhatTheirNotesSay() {
        val outputs = days.drop(1).map { lesson -> lesson.watch.map { TestLessons.trace(it.program).stdout } }
        // Day 25: the row built by print, then println in the inner loop, then after both loops.
        assertEquals(listOf("1 2 3 \n1 2 3 \n", "1 \n2 \n3 \n1 \n2 \n3 \n", "1 2 3 1 2 3 \n"), outputs[0])
        // Day 26: i * j, i + j, only i, only j.
        assertEquals(
            listOf("1 2 3 \n2 4 6 \n3 6 9 \n", "2 3 4 \n3 4 5 \n4 5 6 \n", "111\n222\n333\n", "123\n123\n123\n"),
            outputs[1],
        )
        // Day 27 is the example of LESSON_FORMAT.
        assertEquals(listOf("***\n***\n***\n", "*\n**\n***\n", "10\n"), outputs[2])
        // Day 28: n - i + 1, n - i (the last row is empty), counting down.
        assertEquals(listOf("****\n***\n**\n*\n", "***\n**\n*\n\n", "****\n***\n**\n*\n"), outputs[3])
        // Day 29: spaces then stars, the same with variables, no spaces loop.
        assertEquals(listOf("  *\n **\n***\n", "  *\n **\n***\n", "*\n**\n***\n"), outputs[4])
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) } }
        assertEquals(listOf("-**\n-**\n-**", "4", "Row 1\n123\nRow 2\n123"), answers[1])
        assertEquals(listOf("11 12 13 \n21 22 23 ", "36", "#..\n.#.\n..#", "8"), answers[2])
        assertEquals(listOf("123\n12\n1", "15", "4444\n333\n22\n1", "123\n23\n3"), answers[4])
        assertEquals(listOf("---*\n--**\n-***\n****", "10", "*--\n**-\n***", "*\n-*\n--*\n---*"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        fun cells(number: Int) =
            day(number).trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        assertEquals(
            listOf(
                listOf("1", "1", "1"), listOf("1", "2", "1 2"), listOf("1", "3", "1 2 3"),
                listOf("2", "1", "1"), listOf("2", "2", "1 2"), listOf("2", "3", "1 2 3"),
            ),
            cells(25),
        )
        assertEquals(
            listOf(
                listOf("1", "1", "1"), listOf("1", "2", "2"), listOf("1", "3", "3"),
                listOf("2", "1", "2"), listOf("2", "2", "4"), listOf("2", "3", "6"),
            ),
            cells(26),
        )
        assertEquals(listOf(listOf("1", "5"), listOf("2", "4"), listOf("3", "3"), listOf("4", "2"), listOf("5", "1")), cells(28))
        assertEquals(
            listOf(listOf("1", "3", "1"), listOf("2", "2", "2"), listOf("3", "1", "3"), listOf("4", "0", "4")),
            cells(29),
        )
    }

    @Test
    fun theBuggyCodeOfEveryFixFailsOnItsFirstTest() {
        val grader = TestLessons.grader
        for (lesson in days) {
            val fix = lesson.fix
            val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
            val fixed = grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
            assertTrue("${lesson.id}: the fixed code passes every test", fixed.results.all { it.passed })
            assertTrue("${lesson.id}: the first test of Fix fails", !buggy.results.first().passed)
        }
    }

    /** What the generic feedback says about the planted bugs that only change the shape of the output. */
    @Test
    fun theFixOfDay25AndDay29GetsTheOutputShapeExplanation() {
        fun misconception(number: Int): String? {
            val lesson = day(number)
            val fix = lesson.fix
            val report = TestLessons.grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
            return TestLessons.grader.explain(lesson, report, emptyList(), fix.fixed, fix.tests).misconceptionId
        }
        assertEquals("extra-line-breaks", misconception(25))
        assertEquals("spacing-only", misconception(29))
    }

    /** Every mistake of Write is recognised: the learner who makes it is told its `why`, and sees a replay. */
    @Test
    fun everyMutantIsRecognisedAndReturnsItsWhy() {
        val grader = TestLessons.grader
        for (lesson in days) {
            val write = lesson.write
            for (mutant in write.mutants) {
                val code = Misconceptions.mutate(write.solution, mutant)!!
                val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
                assertTrue("${lesson.id} ${mutant.id}: it fails a test", !report.passed)
                assertTrue("${lesson.id} ${mutant.id}: it compiles", report.rejected.isEmpty())
                val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
                assertEquals("${lesson.id} ${mutant.id}", mutant.why, feedback.why)
                assertEquals("${lesson.id} ${mutant.id}", mutant.id, feedback.misconceptionId)
            }
        }
    }

    @Test
    fun everyNoteAndEveryReplaySitsOnAStepOfItsLine() {
        for (lesson in days) {
            for (segment in lesson.watch) {
                val trace = TestLessons.trace(segment.program)
                for (note in segment.notes) {
                    val index = trace.find(note.at)
                    assertTrue("${lesson.id} ${segment.id}: a note has no step", index != null)
                    assertEquals("${lesson.id} ${segment.id}: ${note.text}", note.at.line, trace.steps[index!!].line)
                }
            }
            for (item in lesson.predict) {
                val trace = TestLessons.trace(item.program)
                for (wrong in item.wrong) {
                    val index = trace.find(wrong.replay)
                    assertTrue("${lesson.id} ${item.id}: a replay has no step", index != null)
                    assertEquals("${lesson.id} ${item.id}: ${wrong.why}", wrong.replay.line, trace.steps[index!!].line)
                }
            }
        }
    }
}
