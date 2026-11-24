package com.javavisual.lesson

import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.trace.WriteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 7 to 12, written for M13 to the specification in CURRICULUM.md. Same idea as
 * [Stage1LessonsTest]: the validator checks the form and the JDK checks every output; this checks
 * what a person would check by hand, and the file-mode Write of Day 12.
 */
class Stage1Days7To12Test {
    private val days = (7..12).map { TestLessons.lesson("java-s01-l%02d".format(it)) }

    @Test
    fun theHeadsAreTheOnesOfTheCurriculum() {
        assertEquals(
            listOf(
                "Comparisons and logical operators", "if, else if, else", "Nested if and braces",
                "switch", "Wrapper types and the ternary operator", "Stage 1 finale: a whole program",
            ),
            days.map { it.title },
        )
        assertEquals((7..12).toList(), days.map { it.day })
        assertEquals(
            listOf("java-s01-l02" to "p1", "java-s01-l07" to "p1", "java-s01-l08" to "p1", "java-s01-l08" to "p1", "java-s01-l08" to "p1", "java-s01-l08" to "p1"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(WriteMode.BODY, WriteMode.BODY, WriteMode.BODY, WriteMode.BODY, WriteMode.BODY, WriteMode.FILE), days.map { it.write.mode })
        assertEquals(listOf(5, 8, 6, 6, 4, 7), days.map { it.write.tests.size })
    }

    @Test
    fun theWatchSegmentsPrintWhatTheirNotesSay() {
        val outputs = days.map { lesson -> lesson.watch.map { TestLessons.trace(it.program).stdout } }
        assertEquals(listOf("true false true\n", "false\ntrue\nfalse\n", "false\n", ""), outputs[0])
        assertEquals(listOf("negative\n", "C\n", "C\n"), outputs[1])
        assertEquals(listOf("12\n", "Thanks\n", "a is small\n"), outputs[2])
        assertEquals(listOf("Wed\n", "Wed\nOther\n", "weekend\n"), outputs[3])
        assertEquals(listOf("402\n42\n", "true\nfalse\ntrue\n", "odd\neven\n"), outputs[4])
        assertEquals(listOf("7\n", "33\n"), outputs[5])
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) } }
        assertEquals(listOf("true false", "false true", "false"), answers[0])
        assertEquals(listOf("big", "fail", "5"), answers[1])
        assertEquals(listOf("big", "two\nthree", "2"), answers[2])
        assertEquals(listOf("two\nthree", "30", "done"), answers[3])
        assertEquals(listOf("1230\n42", "true\nfalse", "9"), answers[4])
        assertEquals(listOf("850", "3 2 false", "high"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        fun cells(day: Int) = days[day - 7].trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells }
        assertEquals(listOf(listOf("10", "false", "true", "false"), listOf("16", "true", "true", "true"), listOf("25", "true", "false", "false")), cells(7))
        assertEquals(listOf(listOf("62", "'-'"), listOf("62", "'-'"), listOf("62", "'-'"), listOf("62", "'C'")), cells(8))
        assertEquals(listOf(listOf("20", "true", "0"), listOf("20", "true", "0"), listOf("20", "true", "12"), listOf("20", "true", "12")), cells(9))
        assertEquals(listOf(listOf("2", "0"), listOf("2", "10"), listOf("2", "110"), listOf("2", "110"), listOf("2", "110")), cells(10))
        assertEquals(listOf(listOf("\"40\"", "0"), listOf("\"40\"", "40"), listOf("\"402\"", "40"), listOf("\"402\"", "42")), cells(11))
        assertEquals(listOf(listOf("12", "0"), listOf("12", "0"), listOf("12", "0"), listOf("12", "33"), listOf("12", "33")), cells(12))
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

    // ---- Day 12: the first file-mode lesson ----

    private val day12 = days.last()
    private val grader = TestLessons.grader

    private fun runFile(code: List<String>) = grader.runTests(day12, WriteMode.FILE, code, day12.write.tests, day12.write.solution)

    @Test
    fun day12TakesTheWholeProgramWhateverStartingValueUnitsHas() {
        val sevenTests = runFile(day12.write.solution.map { if ("int units" in it) "        int units = 5;" else it })
        assertTrue(sevenTests.passed)
        assertEquals(listOf("2700", "0", "250", "500", "507", "1200", "1210"), sevenTests.results.map { it.expected.trim() })
        assertEquals(7, sevenTests.results.size)
    }

    @Test
    fun day12WithoutTheVariableUnitsIsToldWhatMainMustDeclare() {
        val code = day12.write.solution.filterNot { "int units" in it }.map { it.replace("units", "5") }
        val report = runFile(code)
        assertFalse(report.passed)
        assertEquals("H001", report.rejected.single().code)
        val feedback = grader.explain(day12, report, emptyList(), day12.write.solution, day12.write.tests)
        assertEquals("The tests need a variable named units declared in main.", feedback.headline)
    }
}
