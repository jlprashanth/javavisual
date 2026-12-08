package com.javavisual.lesson

import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunResult
import com.javavisual.trace.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 13 to 18, written for M14 to the specification in CURRICULUM.md. Same idea as
 * [Stage1LessonsTest]: the validator checks the form and the JDK checks every output; this checks
 * what a person would check by hand.
 */
class Stage2Days13To18Test {
    private val days = (1..6).map { TestLessons.lesson("java-s02-l%02d".format(it)) }

    @Test
    fun theHeadsAndWarmUpsAreTheOnesOfTheCurriculum() {
        assertEquals(
            listOf(
                "while: repeat while a condition is true", "Adding up in a loop", "for: the same loop on one line",
                "Counting down and stepping by more than one", "do-while, and choosing a loop", "break: leaving a loop early",
            ),
            days.map { it.title },
        )
        assertEquals((13..18).toList(), days.map { it.day })
        // The lessons CURRICULUM names (Day 7, 13, 14, 15, 13, 15), each with an item no other lesson uses.
        assertEquals(
            listOf("java-s01-l07" to "p2", "java-s02-l01" to "p1", "java-s02-l02" to "p1", "java-s02-l03" to "p1", "java-s02-l01" to "p2", "java-s02-l03" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(4, 5, 5, 4, 5, 5), days.map { it.write.tests.size })
    }

    @Test
    fun theWatchSegmentsPrintWhatTheirNotesSay() {
        val outputs = days.map { lesson -> lesson.watch.map { TestLessons.trace(it.program).stdout } }
        assertEquals(listOf("1\n2\n3\ndone\n", "done\n"), outputs[0].take(2))
        assertEquals(listOf("10\n", "4\n", "5\n"), outputs[1])
        assertEquals(listOf("1\n2\n3\n", "1\n2\n3\n", "end\n"), outputs[2])
        assertEquals(listOf("5\n4\n3\n2\n1\n", "1\n3\n5\n7\n9\n"), outputs[3].take(2))
        assertEquals(listOf("do body\n", "1\n", "3\n"), outputs[4])
        assertEquals(listOf("3\n", "21\n", "8\n"), outputs[5])
    }

    /** Acceptance of M14: Day 13's third segment, and Day 16's, stop by themselves at 200 steps. */
    @Test
    fun theEndlessSegmentsStopAtTheStepLimit() {
        for ((lesson, segment) in listOf(0 to 2, 3 to 2)) {
            val program = days[lesson].watch[segment].program
            assertEquals("limit", program.ends)
            val ran = TestLessons.programs.run(LanguageId.JAVA, program) as RunResult.Ran
            assertTrue("${days[lesson].id}: ${ran.trace.outcome}", ran.trace.outcome is Outcome.LimitHit)
            assertEquals(200, ran.trace.steps.size)
        }
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) } }
        assertEquals(listOf("3\n2\n1", "end", "3"), answers[0])
        assertEquals(listOf("16", "1\n3\n6", "2"), answers[1])
        assertEquals(listOf("0\n1\n2", "4", "14"), answers[2])
        assertEquals(listOf("10\n7\n4\n1", "3", "4"), answers[3])
        assertEquals(listOf("1", "3\n2\n1", "0", "13"), answers[4])
        assertEquals(listOf("1\n2", "3", "i = 4", "28"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        fun cells(day: Int) = days[day - 13].trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        // M18 part 2: the table prints the squares, so it is no longer the Write's program.
        assertEquals(listOf(listOf("2", "1"), listOf("3", "1 4"), listOf("4", "1 4 9"), listOf("5", "1 4 9 16")), cells(13))
        assertEquals(listOf(listOf("2", "1"), listOf("3", "3"), listOf("4", "6"), listOf("5", "10"), listOf("6", "15")), cells(14))
        assertEquals(listOf(listOf("1", "3"), listOf("2", "3 6"), listOf("3", "3 6 9"), listOf("4", "3 6 9 12")), cells(15))
        assertEquals(listOf(listOf("1", "1"), listOf("3", "1 3"), listOf("5", "1 3 5"), listOf("7", "1 3 5 7"), listOf("9", "1 3 5 7 9")), cells(16))
        assertEquals(listOf(listOf("40", "1"), listOf("4", "2"), listOf("0", "3")), cells(17))
        assertEquals(
            listOf(listOf("2", "1", "0"), listOf("3", "2", "0"), listOf("4", "3", "0"), listOf("5", "0", "0"), listOf("5", "0", "5")),
            cells(18),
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

    /** Acceptance of M14: Day 13's Fix reports the endless loop with the generic explanation. */
    @Test
    fun day13FixReportsTheEndlessLoopWithTheGenericExplanation() {
        val lesson = days[0]
        val fix = lesson.fix
        val report = TestLessons.grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
        val feedback = TestLessons.grader.explain(lesson, report, emptyList(), fix.fixed, fix.tests)
        assertEquals("The program did not stop.", feedback.headline)
        assertEquals("infinite-loop", feedback.misconceptionId)
        assertEquals("i <= n never becomes false. Nothing in the loop changes it.", feedback.why)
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
