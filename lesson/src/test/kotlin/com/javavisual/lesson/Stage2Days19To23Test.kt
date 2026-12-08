package com.javavisual.lesson

import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 19 to 23, written for M15 to the specification in CURRICULUM.md. The validator checks the
 * form and the JDK checks every output; this checks what a person would check by hand.
 */
class Stage2Days19To23Test {
    private val days = (7..11).map { TestLessons.lesson("java-s02-l%02d".format(it)) }

    @Test
    fun theHeadsAndWarmUpsAreTheOnesOfTheCurriculum() {
        assertEquals(
            listOf(
                "continue: skipping one round", "Counting and flags", "Two variables that change together",
                "Products and powers", "Loops that stop on a value, not a count",
            ),
            days.map { it.title },
        )
        assertEquals((19..23).toList(), days.map { it.day })
        // Day 18, 14, 14, 5, 18 as CURRICULUM says, each with an item no other lesson uses.
        assertEquals(
            listOf("java-s02-l06" to "p1", "java-s02-l02" to "p2", "java-s02-l02" to "p3", "java-s01-l05" to "p1", "java-s02-l06" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(4, 5, 5, 5, 5), days.map { it.write.tests.size })
        assertEquals(listOf(1, 1, 2, 1, 1), days.map { it.trace.size })
    }

    @Test
    fun theWatchSegmentsPrintWhatTheirNotesSay() {
        val outputs = days.map { lesson -> lesson.watch.map { TestLessons.trace(it.program).stdout } }
        assertEquals(listOf("1\n3\n5\n", "1\n3\n5\n", "1\n"), outputs[0])
        assertEquals(listOf("3\n", "true\n", "false\n"), outputs[1])
        assertEquals(listOf("8 5\n", "5\n", "16\n"), outputs[2])
        assertEquals(listOf("32\n", "0\n", "0\n1099511627776\n"), outputs[3])
        assertEquals(listOf("64\n", "64\n", "128\n"), outputs[4])
    }

    /** Day 19's third segment (continue before the update) stops by itself at 200 steps. */
    @Test
    fun theEndlessSegmentStopsAtTheStepLimit() {
        val program = days[0].watch[2].program
        assertEquals("limit", program.ends)
        val ran = TestLessons.programs.run(LanguageId.JAVA, program) as RunResult.Ran
        assertTrue(ran.trace.outcome is Outcome.LimitHit)
        assertEquals(200, ran.trace.steps.size)
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) } }
        assertEquals(listOf("1\n2\n4\n5", "6", "1\n3\n4\n5"), answers[0])
        assertEquals(listOf("4", "2 true", "false 3"), answers[1])
        assertEquals(listOf("8 3", "8", "7 6"), answers[2])
        assertEquals(listOf("81", "120", "-2147483648", "45"), answers[3])
        assertEquals(listOf("27", "4", "4 10", "7"), answers[4])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        fun cells(day: Int, table: Int = 0) =
            days[day - 19].trace[table].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        assertEquals(
            listOf(
                listOf("1", "false", "0"), listOf("2", "true", "1"), listOf("3", "false", "1"),
                listOf("4", "true", "4"), listOf("5", "false", "4"), listOf("6", "true", "9"),
            ),
            cells(19),
        )
        assertEquals(
            listOf(listOf("1", "0"), listOf("2", "0"), listOf("3", "0"), listOf("4", "1"), listOf("5", "1"), listOf("6", "1"), listOf("7", "2")),
            cells(20),
        )
        assertEquals(
            listOf(listOf("1", "1", "1"), listOf("1", "2", "2"), listOf("2", "3", "3"), listOf("3", "5", "5"), listOf("5", "8", "8")),
            cells(21),
        )
        assertEquals(listOf(listOf("2", "50"), listOf("4", "25"), listOf("8", "12"), listOf("16", "6")), cells(21, 1))
        assertEquals((1..6).map { listOf(it.toString(), (1 shl it).toString()) }, cells(22))
        assertEquals(
            listOf(listOf("2", "1"), listOf("4", "2"), listOf("8", "3"), listOf("16", "4"), listOf("32", "5"), listOf("64", "6")),
            cells(23),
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

    /** Day 19's Fix is an endless loop: it gets the generic explanation. */
    @Test
    fun day19FixReportsTheEndlessLoop() {
        val lesson = days[0]
        val fix = lesson.fix
        val report = TestLessons.grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
        val feedback = TestLessons.grader.explain(lesson, report, emptyList(), fix.fixed, fix.tests)
        assertEquals("infinite-loop", feedback.misconceptionId)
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
