package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 30 to 32, written for M17 to the specification in CURRICULUM.md, and the M17 sweep of the
 * Write prompts of Days 13 to 32. The validator checks the form and the JDK checks every output;
 * this checks what a person would check by hand.
 */
class Stage2Days30To32Test {
    private val days = (18..20).map { TestLessons.lesson("java-s02-l%02d".format(it)) }

    private fun day(number: Int) = days[number - 30]

    @Test
    fun theHeadsAndWarmUpsAreTheOnesOfTheCurriculum() {
        assertEquals(
            listOf("break and continue inside nested loops", "Counting pairs", "Stage 2 finale: primes up to n"),
            days.map { it.title },
        )
        assertEquals(listOf(30, 31, 32), days.map { it.day })
        // Day 18 (p3 is marked warmupOk for it, p1 and p2 are Day 19's and Day 23's), Day 27 (p2 was kept free), Day 30.
        assertEquals(
            listOf("java-s02-l06" to "p3", "java-s02-l15" to "p2", "java-s02-l18" to "p1"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(6, 5, 5), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4), days.map { it.write.mutants.size })
        assertEquals(listOf(4, 3, 2), days.map { it.watch.size })
        assertEquals(com.javavisual.trace.WriteMode.FILE, day(32).write.mode)
    }

    @Test
    fun theWatchSegmentsPrintWhatTheirNotesSay() {
        val outputs = days.map { lesson -> lesson.watch.map { TestLessons.trace(it.program).stdout } }
        val pairsOfRow = "1 1\n1 2\n1 3\n1 4\n2 1\n2 2\n"
        assertEquals(
            listOf(
                "1 1\n1 2\n2 1\n2 2\n3 1\n3 2\n",
                "1 1\n1 2\n1 4\n2 1\n2 2\n2 4\n3 1\n3 2\n3 4\n",
                pairsOfRow,
                pairsOfRow,
            ),
            outputs[0],
        )
        // Day 31: the pairs once, every pair twice with the diagonal, the pairs with the diagonal.
        assertEquals(listOf("6\n", "16\n", "10\n"), outputs[1])
        // Day 32: one number, then every number from 2 to 10.
        assertEquals(
            listOf("9 false\n", "2 true\n3 true\n4 false\n5 true\n6 false\n7 true\n8 false\n9 false\n10 false\n"),
            outputs[2],
        )
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        val answers = days.map { lesson -> lesson.predict.map { predictAnswer(it, TestLessons.trace(it.program)).trimEnd(Char(10)) } }
        assertEquals(listOf("1-1\n2-1\n3-1", "9", "1 1\n1 2"), answers[0])
        assertEquals(listOf("1 2\n1 3\n2 3", "10", "21"), answers[1])
        assertEquals(listOf("2", "false", "3"), answers[2])
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        fun cells(number: Int) =
            day(number).trace[0].let { traceTable(it, TestLessons.trace(it.program)).cells.map { row -> row.map { cell -> cell.trim() } } }
        assertEquals(
            listOf(
                listOf("1", "1", "0"), listOf("1", "2", "1"), listOf("1", "3", "2"),
                listOf("2", "1", "2"), listOf("2", "2", "3"), listOf("2", "3", "4"),
                listOf("3", "1", "4"), listOf("3", "2", "5"), listOf("3", "3", "6"),
            ),
            cells(30),
        )
        assertEquals(
            listOf(
                listOf("1", "2", "1"), listOf("1", "3", "2"), listOf("1", "4", "3"),
                listOf("2", "3", "4"), listOf("2", "4", "5"), listOf("3", "4", "6"),
            ),
            cells(31),
        )
        assertEquals(
            listOf(
                listOf("2", "true"), listOf("3", "true"), listOf("4", "false"), listOf("5", "true"), listOf("6", "false"),
                listOf("7", "true"), listOf("8", "false"), listOf("9", "false"), listOf("10", "false"),
            ),
            cells(32),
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

    /** Day 30's bug prints extra pairs, so the generic text says the output is too long. */
    @Test
    fun theFixOfDay30GetsTheOutputTooLongExplanation() {
        val lesson = day(30)
        val fix = lesson.fix
        val report = TestLessons.grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
        assertEquals("output-too-long", TestLessons.grader.explain(lesson, report, emptyList(), fix.fixed, fix.tests).misconceptionId)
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

    /** A learner who stops both loops with a flag, not a label, passes Day 30's Write. */
    @Test
    fun day30WriteAcceptsTheFlagAsWellAsTheLabel() {
        val lesson = day(30)
        val flag = listOf(
            "boolean found = false;",
            "for (int i = 1; i <= n; i++) {",
            "    for (int j = i; j <= n; j++) {",
            "        if (i * j == target) {",
            "            System.out.println(i + \" \" + j);",
            "            found = true;",
            "            break;",
            "        }",
            "    }",
            "    if (found) {",
            "        break;",
            "    }",
            "}",
            "if (!found) {",
            "    System.out.println(\"none\");",
            "}",
        )
        val report = TestLessons.grader.runTests(lesson, lesson.write.mode, flag, lesson.write.tests, lesson.write.solution)
        assertTrue(report.passed)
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

    /**
     * M17 sweep. On the phone (Pixel 6, Write phase) the first line of Day 25's prompt, 56 characters,
     * ran to two lines. No prompt line of a Stage 2 lesson may be that long or longer; the limit is
     * kept clearly under it, so a line of wide letters still fits.
     */
    @Test
    fun noWritePromptLineOfStage2RunsToASecondLineOnThePhone() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        for (id in course.lessonIds.filter { it.startsWith("java-s02-") }) {
            for (line in TestLessons.lesson(id).write.prompt) {
                assertTrue("$id: a prompt line of ${line.length} characters: $line", line.length <= PROMPT_LINE_LIMIT)
            }
        }
    }

    private companion object {
        const val PROMPT_LINE_LIMIT = 50
    }
}
