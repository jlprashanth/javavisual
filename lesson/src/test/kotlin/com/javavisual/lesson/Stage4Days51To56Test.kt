package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.InputKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 51 to 56 (M22), written to `docs/curriculum/stage-04.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds the values the specification gives, which were
 * produced by the JDK when the specification was written, and the Stage 4 rules about Predict input.
 */
class Stage4Days51To56Test {
    private val days = (1..6).map { TestLessons.lesson("java-s04-l%02d".format(it)) }

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf(
                "The last digit, and the rest", "Counting and adding digits", "Reversing a number",
                "Palindrome numbers", "Armstrong numbers", "Factors and perfect numbers",
            ),
            days.map { it.title },
        )
        assertEquals((51..56).toList(), days.map { it.day })
        assertEquals(listOf(4), days.map { it.stage }.distinct())
        assertEquals(
            listOf(
                "java-s01-l02" to "p3", "java-s04-l01" to "p1", "java-s04-l02" to "p1",
                "java-s04-l03" to "p2", "java-s04-l04" to "p1", "java-s02-l08" to "p1",
            ),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(20, 20, 20, 25, 25, 25), days.map { it.minutes })
        assertEquals(listOf(3, 2, 3, 2, 2, 2), days.map { it.watch.size })
        assertEquals(listOf(3, 3, 2, 2, 2, 2), days.map { it.predict.size })
        assertEquals(listOf(6, 5, 6, 6, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(listOf("body", "body", "body", "body", "body", "body"), days.map { it.write.mode.name.lowercase() })
    }

    /** Day 2's `p3` is the warm-up of Day 51, so it is marked (P4 asked for it; LESSON_FORMAT section 4). */
    @Test
    fun dayTwosThirdQuestionIsMarkedAsAWarmUpSource() {
        val item = TestLessons.lesson("java-s01-l02").predict.first { it.id == "p3" }
        assertTrue(item.warmupOk)
        assertEquals(InputKind.CHOICE, item.input)
        assertEquals("w3", item.review)
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).lines().joinToString("\n") { line -> line.trimEnd() }.trimEnd(Char(10)) } }
        assertEquals(listOf("9", "0", "80 0"), answers[0])
        assertEquals(listOf("17", "2", "8"), answers[1])
        assertEquals(listOf("620", "509"), answers[2])
        assertEquals(listOf("0 false", "99"), answers[3])
        assertEquals(listOf("35", "90210 5"), answers[4])
        assertEquals(listOf("4", "16"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        val cells = days.map { lesson ->
            lesson.trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        }
        assertEquals(listOf(listOf("1", "2"), listOf("10", "7"), listOf("100", "0"), listOf("1000", "4")), cells[0])
        assertEquals(listOf(listOf("360", "4", "4"), listOf("36", "0", "4"), listOf("3", "6", "10"), listOf("0", "3", "13")), cells[1])
        assertEquals(listOf(listOf("0", "0"), listOf("8", "8"), listOf("0", "80"), listOf("3", "803")), cells[2])
        assertEquals(
            listOf(listOf("38", "0", "0"), listOf("3", "8", "0"), listOf("0", "83", "0"), listOf("8", "83", "3"), listOf("0", "83", "38")),
            cells[3],
        )
        assertEquals(listOf(listOf("2", "4"), listOf("7", "3"), listOf("0", "2"), listOf("4", "1")), cells[4])
        // Day 56: a smaller input than P4's 10 gives 8 rows (the user's decision in M22).
        assertEquals(
            listOf(
                listOf("1", "0", "0"), listOf("2", "0", "1"), listOf("3", "2", "2"), listOf("4", "0", "2"),
                listOf("5", "3", "3"), listOf("6", "2", "3"), listOf("7", "1", "3"), listOf("8", "0", "3"),
            ),
            cells[5],
        )
        assertTrue("Day 56's table has at most 8 rows", cells[5].size <= 8)
    }

    /** Stage 4 rules: every answer is one line in a text field, and one item of each lesson can be a warm-up. */
    @Test
    fun everyAnswerIsOneLineTypedInATextFieldAndOneItemIsLeftForAWarmUp() {
        for (lesson in days) {
            for (item in lesson.predict) {
                assertEquals("${lesson.id} ${item.id}: Stage 4 has only text items", InputKind.TEXT, item.input)
                val answer = predictAnswer(item, TestLessons.trace(item.program)).trimEnd(Char(10))
                assertTrue("${lesson.id} ${item.id}: the answer is one line", !answer.contains(Char(10)))
            }
            assertEquals("${lesson.id}: one warm-up source", 1, lesson.predict.count { it.warmupOk })
        }
    }

    /** Quality bar item 3: Days 55 and 56 each have a segment that is the one before with a single change. */
    @Test
    fun days55And56HaveASegmentThatIsThePreviousOneWithOneChange() {
        for (lesson in days.filter { it.day == 55 || it.day == 56 }) {
            val first = lesson.watch[0].program.code
            val second = lesson.watch[1].program.code
            assertEquals("${lesson.id}: same length", first.size, second.size)
            val changed = first.indices.count { first[it] != second[it] }
            assertEquals("${lesson.id}: exactly one line differs", 1, changed)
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
