package com.javavisual.lesson

import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 1 to 6, written for M12 to the specification in CURRICULUM.md. The validator checks their
 * form and the real JDK checks every output. This checks what a person would check by hand:
 * that the answers, the table cells and the outputs the sentences of the lessons talk about are
 * the ones the sentences say, and that every note and every replay sits on a step of the line it
 * is about.
 */
class Stage1LessonsTest {
    private val days = (1..6).map { TestLessons.lesson("java-s01-l0$it") }

    @Test
    fun theHeadsAreTheOnesOfTheCurriculum() {
        assertEquals(
            listOf(
                "Variables hold values", "Integer division and remainder", "double and mixed arithmetic",
                "Casting and char", "Overflow and long", "Changing variables: =, +=, ++ and --",
            ),
            days.map { it.title },
        )
        assertEquals((1..6).toList(), days.map { it.day })
        assertEquals(
            listOf(null, "java-s01-l01" to "p1", "java-s01-l02" to "p1", "java-s01-l03" to "p1", "java-s01-l03" to "p2", "java-s01-l01" to "p2"),
            days.map { d -> d.warmup?.let { it.lesson to it.item } },
        )
    }

    @Test
    fun theWatchSegmentsPrintWhatTheirNotesSay() {
        val outputs = days.map { lesson -> lesson.watch.map { TestLessons.trace(it.program).stdout } }
        assertEquals(listOf("5\n8\n", "9\n5\n", "abc\nd\n"), outputs[0])
        assertEquals(listOf("3\n1\n-3\n-1\n", "2 min 5 sec\n", "9\n481\n"), outputs[1])
        assertEquals(listOf("3\n3.5\n", "3.0\n3.5\n", "0.0\n2.0\n5\n"), outputs[2])
        assertEquals(listOf("3\n-3\n", "3.5\n3.0\n", "98\nb\n3\n", "15\n3\n4\n"), outputs[3])
        assertEquals(listOf("2147483647\n-2147483648\n", "1410065408\n10000000000\n", "6000000000\n2147483648\n"), outputs[4])
        assertEquals(listOf("21\n", "5 7 7\n", "2 1\n", "2 2\n"), outputs[5])
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) } }
        assertEquals(listOf("5\n4", "10", "xyz\nw\nv"), answers[0])
        assertEquals(listOf("3\n2", "30", "0\n8"), answers[1])
        assertEquals(listOf("4.0", "0.5", "6.5"), answers[2])
        assertEquals(listOf("9", "0.75\n0.0", "101", "2\n6"), answers[3])
        assertEquals(listOf("-2147483648", "-1794967296\n2500000000", "5000000000"), answers[4])
        assertEquals(listOf("14", "3 5", "5"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        fun cells(day: Int) = days[day - 1].trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells }
        assertEquals(listOf(listOf("5", "5"), listOf("5", "6"), listOf("11", "6"), listOf("11", "5")), cells(1))
        assertEquals(listOf(listOf("4819", "9", "0"), listOf("481", "9", "0"), listOf("481", "9", "1"), listOf("48", "9", "1")), cells(2))
        assertEquals(listOf(listOf("3.0", "0.0"), listOf("3.0", "3.5"), listOf("6.5", "3.5"), listOf("6.5", "7.0")), cells(3))
        assertEquals(listOf(listOf("99", "'a'"), listOf("99", "'c'"), listOf("2", "'c'")), cells(4))
        assertEquals(listOf(listOf("-294967296", "0"), listOf("-294967296", "-294967296"), listOf("-294967296", "4000000000")), cells(5))
        assertEquals(listOf(listOf("1", "2", "1"), listOf("2", "2", "1"), listOf("2", "1", "1")), cells(6))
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
}
