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
 * Days 39 to 44 (M20), written to `docs/curriculum/stage-03.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds the values the specification gives, which were
 * produced by the JDK when the specification was written, and the Stage 3 rules about Predict input.
 */
class Stage3Days39To44Test {
    private val days = (7..12).map { TestLessons.lesson("java-s03-l%02d".format(it)) }

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf("Pyramid", "Upside-down pyramid", "Diamond", "Hollow square", "Hollow triangle", "Hollow pyramid and hollow diamond"),
            days.map { it.title },
        )
        assertEquals((39..44).toList(), days.map { it.day })
        assertEquals(listOf(3), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s03-l06" to "p3", "java-s03-l07" to "p2", "java-s03-l08" to "p2", "java-s03-l02" to "p3", "java-s03-l10" to "p3", "java-s03-l11" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(2, 2, 3, 2, 2, 2), days.map { it.watch.size })
        assertEquals(listOf(2, 2, 2, 3, 3, 2), days.map { it.predict.size })
        assertEquals(listOf(5, 5, 5, 5, 5, 5), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 4, 4), days.map { it.write.mutants.size })
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).lines().joinToString("\n") { line -> line.trimEnd() }.trimEnd(Char(10)) } }
        assertEquals(listOf("1\n123\n12345", "7"), answers[0])
        assertEquals(listOf(".*.\n..*..\n...*...", "7"), answers[1])
        assertEquals(listOf("*\n**\n***\n**\n*", "3"), answers[2])
        assertEquals(listOf("#  #\n#  #\n#  #\n#  #", "####\n #\n  #\n   #", "16"), answers[3])
        assertEquals(listOf("...*\n..*\n.*\n*", "15", "****\n*\n*\n*"), answers[4])
        assertEquals(listOf("....*\n ..*\n  *", "16"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        val cells = days.map { lesson ->
            lesson.trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        }
        assertEquals(listOf(listOf("1", "3", "1"), listOf("2", "2", "3"), listOf("3", "1", "5"), listOf("4", "0", "7")), cells[0])
        assertEquals(listOf(listOf("1", "0", "7"), listOf("2", "1", "5"), listOf("3", "2", "3"), listOf("4", "3", "1")), cells[1])
        assertEquals(listOf(listOf("1", "2", "1"), listOf("2", "1", "3"), listOf("3", "0", "5"), listOf("2", "1", "3"), listOf("1", "2", "1")), cells[2])
        assertEquals(listOf(listOf("1", "1", "true"), listOf("1", "2", "true"), listOf("1", "3", "true"), listOf("2", "1", "true"), listOf("2", "2", "false"), listOf("2", "3", "true"), listOf("3", "1", "true"), listOf("3", "2", "true"), listOf("3", "3", "true")), cells[3])
        assertEquals(listOf(listOf("1", "1", "true"), listOf("2", "1", "true"), listOf("2", "2", "true"), listOf("3", "1", "true"), listOf("3", "2", "false"), listOf("3", "3", "true"), listOf("4", "1", "true"), listOf("4", "2", "true"), listOf("4", "3", "true"), listOf("4", "4", "true")), cells[4])
        assertEquals(listOf(listOf("1", "1", "true"), listOf("2", "1", "true"), listOf("2", "2", "false"), listOf("2", "3", "true"), listOf("3", "1", "true"), listOf("3", "2", "true"), listOf("3", "3", "true"), listOf("3", "4", "true"), listOf("3", "5", "true")), cells[5])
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
