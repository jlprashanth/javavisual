package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.shown
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.Event
import com.javavisual.trace.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Day 24, "A loop inside a loop", written for this milestone to the specification in
 * CURRICULUM.md. The validator checks its form; this checks that every note and every replay
 * sits on the step its sentence talks about.
 */
class Day24LessonTest {
    private val lesson = TestLessons.day24
    private val grader = TestLessons.grader

    private fun stepAt(program: com.javavisual.lesson.model.Program, ref: StepRef): Step {
        val trace = TestLessons.trace(program)
        return trace.steps[trace.find(ref)!!]
    }

    @Test
    fun theHeadOfTheLessonIsTheOneOfTheCurriculum() {
        assertEquals("java-s02-l12", lesson.id)
        assertEquals(24, lesson.day)
        assertEquals("A loop inside a loop", lesson.title)
        assertNull("it is the first lesson of the course for now", lesson.warmup)
    }

    @Test
    fun theNotesOfTheFirstSegmentSitOnTheirSteps() {
        val w1 = lesson.watch[0]
        assertEquals("11\n12\n21\n22\n31\n32\n", TestLessons.trace(w1.program).stdout)

        // "j is 3. 3 <= 2 is false, so the inner loop ends. i is still 1."
        val ends = stepAt(w1.program, w1.notes[0].at)
        assertEquals("3 <= 2", (ends.event as Event.Condition).evaluated)
        assertEquals("1", ends.shown("i"))
        // "i is 2 now. The inner loop starts again, and j is back at 1."
        val again = stepAt(w1.program, w1.notes[1].at)
        assertEquals("2", again.shown("i"))
        assertEquals("1", again.shown("j"))
        // "3 outer rounds, each with 2 inner steps: 6 pairs."
        val done = stepAt(w1.program, w1.notes[2].at)
        assertEquals("4 <= 3", (done.event as Event.Condition).evaluated)
        assertEquals(TestLessons.trace(w1.program).stdout.length, done.outLen)
    }

    @Test
    fun theCountingSegmentsCountTwelveBothWays() {
        val (w2, w3) = lesson.watch[1] to lesson.watch[2]
        assertEquals("12\n", TestLessons.trace(w2.program).stdout)
        assertEquals("12\n", TestLessons.trace(w3.program).stdout)
        // "One outer round is done. It took 4 inner steps."
        val row = stepAt(w2.program, w2.notes[0].at)
        assertEquals("4", row.shown("count"))
        assertEquals("1", row.shown("i"))
        // "Now one outer round has only 3 inner steps."
        val shortRow = stepAt(w3.program, w3.notes[0].at)
        assertEquals("3", shortRow.shown("count"))
        assertEquals("1", shortRow.shown("i"))
        assertEquals("3", shortRow.shown("j"))
        // The two programs differ in their two limits and in nothing else.
        assertEquals(2, w2.program.code.indices.count { w2.program.code[it] != w3.program.code[it] })
    }

    @Test
    fun theDerivedAnswers() {
        fun answer(index: Int) = predictAnswer(lesson.predict[index], TestLessons.trace(lesson.predict[index].program))
        assertEquals("11 12 13 21 22 23 ", answer(0))
        assertEquals("15", answer(1))
        assertEquals("123\n123\n", answer(2))
    }

    @Test
    fun theWarmupItemForDay27IsAChoiceThatMayBeReused() {
        val p1 = lesson.predict[0]
        assertEquals(TestLessons.example.warmup!!.item, p1.id)
        assertTrue(p1.warmupOk)
        assertEquals("w1", p1.review)
        assertNull(grader.gradePredict(lesson, p1, "11 12 13 21 22 23"))
    }

    @Test
    fun theReplaysOfTheFirstItemShowWhereTheThinkingBreaks() {
        val p1 = lesson.predict[0]
        // "That moves i first. The inner counter j moves first."
        val jMoves = stepAt(p1.program, p1.wrong[0].replay)
        assertEquals("2", jMoves.shown("j"))
        assertEquals("1", jMoves.shown("i"))
        // "It starts again when i becomes 2."
        val again = stepAt(p1.program, p1.wrong[1].replay)
        assertEquals("2", again.shown("i"))
        assertEquals("1", again.shown("j"))
        // "For each i, j goes through 1, 2 and 3." The second pair is 12, not 22.
        assertEquals(Event.Print("12 "), stepAt(p1.program, p1.wrong[2].replay).event)

        val feedback = grader.gradePredict(lesson, p1, "11 21 12 22 13 23")!!
        assertEquals(p1.wrong[0].why, feedback.why)
    }

    @Test
    fun theReplaysOfTheOtherItems() {
        val p2 = lesson.predict[1]
        // "8 is 5 + 3 ...": the inner loop starts a second time.
        assertEquals("2", stepAt(p2.program, p2.wrong[0].replay).shown("i"))
        // "5 is the number of outer rounds. Each of them runs count++ 3 times.": the second count++ of round 1.
        val second = stepAt(p2.program, p2.wrong[1].replay)
        assertEquals("2", second.shown("count"))
        assertEquals("1", second.shown("i"))

        val p3 = lesson.predict[2]
        // "The outer limit 2 is the number of rows.": the outer check that fails.
        assertEquals("3 <= 2", (stepAt(p3.program, p3.wrong[0].replay).event as Event.Condition).evaluated)
        // "This prints j, and j goes 1, 2, 3 in every row."
        assertEquals(Event.Print("2"), stepAt(p3.program, p3.wrong[1].replay).event)
        // "println() runs each time the inner loop has finished."
        assertEquals(Event.Print("\n"), stepAt(p3.program, p3.wrong[2].replay).event)
    }

    @Test
    fun theBugLeavesOnlyTheFirstRowWithStars() {
        val fix = lesson.fix
        val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
        assertEquals("***\n***\n***\n", buggy.results[0].expected)
        assertEquals("***\n\n\n", buggy.results[0].actual)
        // With one row the bug does not show.
        assertEquals(listOf(false, false, true), buggy.results.map { it.passed })
        assertTrue(grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed).passed)
    }

    @Test
    fun theSolutionPrintsTheRectanglesOfTheCurriculum() {
        val write = lesson.write
        val report = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
        assertTrue(report.passed)
        assertEquals(listOf("****\n****\n****\n", "*\n", "*****\n", "*\n*\n*\n", ""), report.results.map { it.expected })
    }

    @Test
    fun everyMutantIsToldItsOwnWhy() {
        val write = lesson.write
        for (mutant in write.mutants) {
            val code = Misconceptions.mutate(write.solution, mutant)!!
            val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
            val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
            assertEquals(mutant.id, mutant.id, feedback.misconceptionId)
            assertEquals(mutant.id, mutant.why, feedback.why)
        }
    }

    @Test
    fun swappingBothLimitsIsNotAMutantAndGetsAGenericRule() {
        // CURRICULUM names "rows and columns swapped"; a mutant changes one line, and this takes two.
        val write = lesson.write
        val swapped = write.solution.toMutableList().also {
            it[0] = "for (int i = 1; i <= cols; i++) {"
            it[1] = "    for (int j = 1; j <= rows; j++) {"
        }
        val report = grader.runTests(lesson, write.mode, swapped, write.tests, write.solution)
        val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
        assertEquals("extra-line-breaks", feedback.misconceptionId)
        assertEquals("Line 1, position 4: expected \"*\", but your code ended the line.", feedback.headline)
    }
}
