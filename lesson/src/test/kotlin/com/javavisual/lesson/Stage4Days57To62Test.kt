package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.InputKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 57 to 62 (M23), written to `docs/curriculum/stage-04.md`. The validator checks the form and
 * the JDK checks every output (V13); this holds the values the specification gives, which were
 * produced by the JDK when the specification was written, and the Stage 4 rules about Predict input.
 */
class Stage4Days57To62Test {
    private val days = (7..12).map { TestLessons.lesson("java-s04-l%02d".format(it)) }

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf(
                "Is it prime?", "Primes in a range", "Factorial", "Fibonacci", "GCD and LCM",
                "Stage 4 finale: Armstrong numbers in a range",
            ),
            days.map { it.title },
        )
        assertEquals((57..62).toList(), days.map { it.day })
        assertEquals(listOf(4), days.map { it.stage }.distinct())
        assertEquals(
            listOf(
                "java-s04-l06" to "p2", "java-s04-l07" to "p2", "java-s01-l05" to "p2",
                "java-s02-l09" to "p2", "java-s02-l09" to "p1", "java-s04-l05" to "p2",
            ),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(20, 25, 20, 20, 25, 30), days.map { it.minutes })
        assertEquals(listOf(3, 2, 3, 2, 3, 2), days.map { it.watch.size })
        assertEquals(listOf(3, 2, 2, 2, 2, 2), days.map { it.predict.size })
        assertEquals(listOf(7, 6, 6, 6, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(listOf("body", "body", "body", "body", "body", "file"), days.map { it.write.mode.name.lowercase() })
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).lines().joinToString("\n") { line -> line.trimEnd() }.trimEnd(Char(10)) } }
        assertEquals(listOf("6", "3 x 15", "true"), answers[0])
        assertEquals(listOf("2", "15"), answers[1])
        assertEquals(listOf("true", "10"), answers[2])
        assertEquals(listOf("3 5", "0110110"), answers[3])
        assertEquals(listOf("7", "20 8 5"), answers[4])
        assertEquals(listOf("3 13", "2 5 9"), answers[5])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        val cells = days.map { lesson ->
            lesson.trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        }
        assertEquals(listOf(listOf("1", "100"), listOf("2", "50"), listOf("4", "25"), listOf("5", "20"), listOf("10", "10")), cells[0])
        // Day 58: a range of 10 to 17 (P4 had 10 to 19) gives 8 rows (the user's decision in M23).
        assertEquals(
            listOf(
                listOf("10", "false", "0"), listOf("11", "true", "0"), listOf("12", "false", "1"), listOf("13", "true", "1"),
                listOf("14", "false", "2"), listOf("15", "false", "2"), listOf("16", "false", "2"), listOf("17", "true", "2"),
            ),
            cells[1],
        )
        assertTrue("Day 58's table has at most 8 rows", cells[1].size <= 8)
        assertEquals(listOf(listOf("1", "3", "3"), listOf("2", "9", "12"), listOf("3", "27", "39"), listOf("4", "81", "120")), cells[2])
        assertEquals(
            listOf(listOf("1", "3", "3"), listOf("3", "4", "4"), listOf("4", "7", "7"), listOf("7", "11", "11"), listOf("11", "18", "18")),
            cells[3],
        )
        assertEquals(
            listOf(listOf("40", "25", "25"), listOf("25", "15", "15"), listOf("15", "10", "10"), listOf("10", "5", "5"), listOf("5", "0", "0")),
            cells[4],
        )
        assertEquals(
            listOf(listOf("9", "0", "9"), listOf("10", "1", "0"), listOf("10", "0", "1"), listOf("11", "1", "1"), listOf("11", "0", "2")),
            cells[5],
        )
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

    /** Quality bar item 3: Days 57 and 59 each have a segment that is the one before with a single changed line. */
    @Test
    fun days57And59HaveASegmentThatIsThePreviousOneWithOneChange() {
        fun changedLines(a: List<String>, b: List<String>): Int {
            assertEquals("same length", a.size, b.size)
            return a.indices.count { a[it] != b[it] }
        }
        assertEquals(1, changedLines(days[0].watch[1].program.code, days[0].watch[2].program.code))
        assertEquals(1, changedLines(days[2].watch[1].program.code, days[2].watch[2].program.code))
    }

    /** Day 62's second Watch peels the range loop's own counter: it never ends, and says so. */
    @Test
    fun day62sSecondWatchEndsAtTheStepLimit() {
        val watch = days[5].watch[1]
        assertEquals("limit", watch.program.ends)
        assertTrue(TestLessons.trace(watch.program).steps.size >= 200)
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
