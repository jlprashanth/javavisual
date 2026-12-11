package com.javavisual.app.ui.lesson

import com.javavisual.app.ProgressStore
import com.javavisual.app.assetText
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.testScope
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.Phase
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fix and Write in `functions` mode on the development lesson (M25): the editor holds the learner's
 * methods between a fixed `public class Main {` above and the read-only `main` with the test's driver
 * below, and a method that does not fit the driver is told in the lesson's generic words.
 */
class LessonFunctionsModeTest {
    private val id = "java-s00-l01"
    private val store = ProgressStore()
    private val registry = buildRegistry()
    private val programs = Programs(registry)
    private val lessons = LessonRepository({ path -> assetText(path, realCourse = true) }, Dispatchers.Unconfined, withDevelopment = true)

    private fun open(phase: Phase) = LessonViewModel(
        id, lessons, store.repository(unlockAll = true), programs, registry, Dispatchers.Unconfined,
        { language -> Grader(programs, lessons.genericFeedback(language)) }, testScope(), testScope(), store.clock,
    ).also { it.selectPhase(phase) }

    private fun row(): LessonProgressEntity = store.lessons.rows.value.getValue(id)

    private val solution = "static int total = 0;\n\nstatic int add(int n) {\n    total = total + n;\n    return total;\n}"

    @Test
    fun theWriteEditorStartsEmptyBetweenTheClassLineAndTheReadOnlyMain() {
        val code = open(Phase.WRITE).state.value.code!!
        val frame = code.frame!!
        assertEquals("public class Main {", frame.header)
        // A blank line, then main with the driver of the example test, and the two closing braces.
        assertEquals(
            "\n    public static void main(String[] args) {\n        System.out.println(add(5));\n    }\n}",
            frame.footer,
        )
        assertEquals(2, frame.firstLineNumber)
        assertEquals(4, frame.indent)
        assertEquals("", code.start.text)
        // The prompt names the method and shows no header; the example is named by its call.
        assertEquals(ExampleUi("add(5)", "5"), code.example)
        assertTrue(code.task.none { "static" in it || "int add" in it })
    }

    @Test
    fun theFixEditorStartsWithTheBuggyMethodAndTheDriverOfTheFirstTest() {
        val code = open(Phase.FIX).state.value.code!!
        val frame = code.frame!!
        assertEquals("public class Main {", frame.header)
        assertTrue("System.out.println(sumTo(4));" in frame.footer)
        assertEquals(2, frame.firstLineNumber)
        assertTrue(code.start.text.startsWith("static int sumTo(int n) {"))
    }

    @Test
    fun aRightSolutionPassesTheLessonWithItsStaticFieldFirst() {
        val lesson = open(Phase.WRITE)
        lesson.runCode(solution)
        assertEquals(LessonProgressEntity.PASSED, row().state)
        assertEquals(Phase.DONE, lesson.state.value.shown)
        // The Done page shows the learner's methods inside the assembled program, the class line above them dimmed.
        val done = lesson.state.value.done!!
        assertTrue(done.yours!!.source.startsWith("public class Main {\n    static int total = 0;\n"))
        assertEquals(2..7, done.yours!!.editableLines)
        assertNotNull(done.solution)
    }

    private fun told(code: String): String {
        val lesson = open(Phase.WRITE)
        lesson.runCode(code)
        val shown = lesson.state.value.code!!
        // The program did not fit the tests: no result page, no failed attempt, and the reason.
        assertNull(shown.result)
        assertEquals(0, row().failedWriteRuns)
        return shown.rejectedWhy!!
    }

    @Test
    fun aMethodThatPrintsAndIsVoidIsToldThatPrintingIsNotReturning() {
        assertEquals(
            "add(5) needs a value back. Your method prints instead of returning.",
            told("static int total = 0;\n\nstatic void add(int n) {\n    total = total + n;\n    System.out.println(total);\n}"),
        )
    }

    @Test
    fun aMethodWithoutStaticIsToldAMethodCalledFromMainMustBeStatic() {
        assertEquals(
            "add(5) is called from main, which is static. Your method must be static too.",
            told("static int total = 0;\n\nint add(int n) {\n    total = total + n;\n    return total;\n}"),
        )
    }

    @Test
    fun aMethodWithTwoParametersIsToldItDoesNotFitAndIsShownTheCall() {
        assertEquals(
            "add(5) does not fit the parameters of your method. Check how many there are and their types.",
            told("static int total = 0;\n\nstatic int add(int a, int b) {\n    total = total + a + b;\n    return total;\n}"),
        )
    }

    @Test
    fun aWrongAnswerIsReplayedOnTheLearnersOwnMethods() {
        val lesson = open(Phase.WRITE)
        // The old total is given back: a mutant of the lesson.
        lesson.runCode("static int total = 0;\n\nstatic int add(int n) {\n    total = total + n;\n    return total - n;\n}")
        val result = lesson.state.value.code!!.result!!
        assertFalse(result.passed)
        assertEquals("This gives back the total from before the call. Add first, then give back the new total.", result.why)
        assertEquals(1, row().failedWriteRuns)
        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        // The learner's code, with the driver of the test that failed, in the assembled program; the learner's lines are 2 to 7.
        assertTrue("return total - n;" in replay.player.trace.source)
        assertEquals(2..7, replay.player.editableLines)
    }

    @Test
    fun theFixIsSolvedByTakingTheReturnOutOfTheLoop() {
        val lesson = open(Phase.FIX)
        lesson.runCode("static int sumTo(int n) {\n    int sum = 0;\n    for (int i = 1; i <= n; i++) {\n        sum += i;\n    }\n    return sum;\n}")
        val result = lesson.state.value.code!!.result!!
        assertTrue(result.passed)
        assertEquals("return ends the method at once. Inside the loop it stopped after the first round. It belongs after the loop.", result.bugWhy)
    }
}
