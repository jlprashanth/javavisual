package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.InputKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 33 to 38 (M19), written to `docs/curriculum/stage-03.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds the values the specification gives, which were
 * produced by the JDK when the specification was written, and the Stage 3 rules about Predict input.
 */
class Stage3Days33To38Test {
    private val days = (1..6).map { TestLessons.lesson("java-s03-l%02d".format(it)) }

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf("Reading a pattern", "Solid square and rectangle", "Left triangle", "Upside-down left triangle", "Right-aligned triangle", "Upside-down right-aligned triangle"),
            days.map { it.title },
        )
        assertEquals((33..38).toList(), days.map { it.day })
        assertEquals(listOf(3), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s02-l16" to "p2", "java-s02-l13" to "p2", "java-s02-l14" to "p1", "java-s03-l01" to "p2", "java-s02-l17" to "p2", "java-s03-l04" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(3, 3, 3, 3, 2, 2), days.map { it.watch.size })
        assertEquals(listOf(2, 3, 3, 2, 2, 3), days.map { it.predict.size })
        assertEquals(listOf(4, 5, 5, 5, 5, 5), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 4, 4), days.map { it.write.mutants.size })
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) } }
        assertEquals(listOf("#\n####\n#########", "11"), answers[0])
        assertEquals(listOf("##\n##\n##\n##", "*\n**\n---\n---", "12"), answers[1])
        assertEquals(listOf("1\n10\n101\n1010", "*\n.*\n..*\n...*", "4"), answers[2])
        assertEquals(listOf("1\n21\n321", "4"), answers[3])
        assertEquals(listOf("    *\n  **\n***", "12"), answers[4])
        assertEquals(listOf("***\n-**\n--*", "333\n22\n1", "5"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        val cells = days.map { lesson ->
            lesson.trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        }
        assertEquals(listOf(listOf("1", "3"), listOf("2", "4"), listOf("3", "5"), listOf("4", "6")), cells[0])
        assertEquals(listOf(listOf("1", "1", "#"), listOf("1", "2", "##"), listOf("2", "1", "#"), listOf("2", "2", "##"), listOf("1", "1", "."), listOf("2", "1", "."), listOf("2", "2", "..")), cells[1])
        assertEquals(listOf(listOf("1", "1", "1"), listOf("2", "1", "1"), listOf("2", "2", "0"), listOf("3", "1", "1"), listOf("3", "2", "0"), listOf("3", "3", "1")), cells[2])
        assertEquals(listOf(listOf("1", "3"), listOf("1", "2"), listOf("1", "1"), listOf("2", "4"), listOf("2", "3"), listOf("2", "2"), listOf("2", "1")), cells[3])
        assertEquals(listOf(listOf("1", "6", "1"), listOf("2", "4", "2"), listOf("3", "2", "3"), listOf("4", "0", "4")), cells[4])
        assertEquals(listOf(listOf("1", "0", "4"), listOf("2", "1", "3"), listOf("3", "2", "2"), listOf("4", "3", "1")), cells[5])
    }

    /** Stage 3 rules: a picture is typed on the grid, a single value in a text field, and nothing is a choice. */
    @Test
    fun everyPictureAnswerIsTypedOnTheGridAndOneTextItemIsLeftForAWarmUp() {
        for (lesson in days) {
            for (item in lesson.predict) {
                assertTrue("${lesson.id} ${item.id}: no choice in Stage 3", item.input != InputKind.CHOICE)
                val answer = predictAnswer(item, TestLessons.trace(item.program)).trimEnd(Char(10))
                if (item.ask.kind == AskKind.OUTPUT) {
                    assertEquals("${lesson.id} ${item.id}", InputKind.GRID, item.input)
                    assertTrue("${lesson.id} ${item.id}: a picture", answer.contains(Char(10)))
                } else {
                    assertEquals("${lesson.id} ${item.id}", InputKind.TEXT, item.input)
                }
                assertTrue("${lesson.id} ${item.id}: a grid item is no warm-up source", !(item.warmupOk && item.input == InputKind.GRID))
            }
            assertEquals("${lesson.id}: one warm-up source", 1, lesson.predict.count { it.warmupOk })
        }
    }

    @Test
    fun theBuggyCodeOfEveryFixFailsAndTheFixedCodePasses() {
        val grader = TestLessons.grader
        for (lesson in days) {
            val fix = lesson.fix
            val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
            val fixed = grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
            assertTrue("${lesson.id}: the fixed code passes every test", fixed.results.all { it.passed })
            assertTrue("${lesson.id}: the buggy code fails a test", buggy.results.any { !it.passed })
        }
    }

    /** Every mistake of Write is recognised: the learner who makes it is told its `why`. */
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
    fun theReferenceSolutionPassesItsOwnTests() {
        val grader = TestLessons.grader
        for (lesson in days) {
            val write = lesson.write
            val report = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
            assertTrue("${lesson.id}: the solution passes every test", report.passed)
        }
    }
}
