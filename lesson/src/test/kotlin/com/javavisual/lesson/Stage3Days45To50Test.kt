package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.InputKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 45 to 50 (M21), written to `docs/curriculum/stage-03.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds the values the specification gives, which were
 * produced by the JDK when the specification was written, and the Stage 3 rules about Predict input.
 */
class Stage3Days45To50Test {
    private val days = (13..18).map { TestLessons.lesson("java-s03-l%02d".format(it)) }

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf("Number triangles", "Floyd's triangle", "Palindrome rows", "Letter patterns", "Pascal's triangle", "Stage 3 finale: butterfly"),
            days.map { it.title },
        )
        assertEquals((45..50).toList(), days.map { it.day })
        assertEquals(listOf(3), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s03-l03" to "p3", "java-s03-l13" to "p2", "java-s03-l14" to "p2", "java-s01-l04" to "p3", "java-s02-l10" to "p1", "java-s03-l09" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(3, 2, 2, 2, 3, 2), days.map { it.watch.size })
        assertEquals(listOf(2, 2, 2, 2, 2, 2), days.map { it.predict.size })
        assertEquals(listOf(5, 5, 5, 5, 5, 5), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(listOf("body", "body", "body", "body", "body", "file"), days.map { it.write.mode.name.lowercase() })
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).lines().joinToString("\n") { line -> line.trimEnd() }.trimEnd(Char(10)) } }
        assertEquals(listOf("1!\n22!\n333!", "10"), answers[0])
        assertEquals(listOf("1 2 3\n4 5 6\n7 8 9", "16"), answers[1])
        assertEquals(listOf("1:\n2:2\n3:23\n4:234", "9"), answers[2])
        assertEquals(listOf("B\nBC\nBCD", "E"), answers[3])
        assertEquals(listOf("1\n2 4\n8 16 32", "20"), answers[4])
        assertEquals(listOf("*\n**\n**\n*", "6"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        val cells = days.map { lesson ->
            lesson.trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        }
        assertEquals(listOf(listOf("1", "1", "1"), listOf("2", "1", "2"), listOf("2", "2", "6"), listOf("3", "1", "3"), listOf("3", "2", "9"), listOf("3", "3", "18")), cells[0])
        assertEquals(listOf(listOf("1", "1", "1"), listOf("2", "1", "2"), listOf("2", "2", "3"), listOf("3", "1", "4"), listOf("3", "2", "5"), listOf("3", "3", "6")), cells[1])
        assertEquals(listOf(listOf("1", "1"), listOf("2", "12"), listOf("3", "123"), listOf("2", "1232"), listOf("1", "12321")), cells[2])
        assertEquals(listOf(listOf("1", "1", "'A'"), listOf("2", "1", "'A'"), listOf("2", "2", "'B'"), listOf("3", "1", "'A'"), listOf("3", "2", "'B'"), listOf("3", "3", "'C'")), cells[3])
        assertEquals(listOf(listOf("0", "1"), listOf("1", "4"), listOf("2", "6"), listOf("3", "4"), listOf("4", "1")), cells[4])
        assertEquals(listOf(listOf("1", "1", "4"), listOf("2", "2", "2"), listOf("3", "3", "0")), cells[5])
    }

    /** Stage 3 rules: a picture is typed on the grid, a single value in a text field, and nothing is a choice. */
    @Test
    fun everyPictureAnswerIsTypedOnTheGridAndOneTextItemIsLeftForAWarmUp() {
        for (lesson in days) {
            for (item in lesson.predict) {
                assertTrue("${lesson.id} ${item.id}: no choice in Stage 3", item.input != InputKind.CHOICE)
                val answer = predictAnswer(item, TestLessons.trace(item.program)).trimEnd(Char(10))
                val picture = answer.contains(Char(10))
                assertEquals("${lesson.id} ${item.id}", if (picture) InputKind.GRID else InputKind.TEXT, item.input)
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
