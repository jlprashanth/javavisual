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
 * Fix and Write in `types` mode on the development lesson (M39): the editor holds the learner's classes
 * from line 1, with a read-only `Main` below them whose `main` is the test's driver, and a class that
 * does not fit the driver is told in the lesson's generic words.
 */
class LessonTypesModeTest {
    private val id = "java-s00-l02"
    private val store = ProgressStore()
    private val registry = buildRegistry()
    private val programs = Programs(registry)
    private val lessons = LessonRepository({ path -> assetText(path, realCourse = true) }, Dispatchers.Unconfined, withDevelopment = true)

    private fun open(phase: Phase) = LessonViewModel(
        id, lessons, store.repository(unlockAll = true), programs, registry, Dispatchers.Unconfined,
        { language -> Grader(programs, lessons.genericFeedback(language)) }, testScope(), testScope(), store.clock,
    ).also { it.selectPhase(phase) }

    private fun row(): LessonProgressEntity = store.lessons.rows.value.getValue(id)

    private val solution =
        "class Tally {\n    int count = 0;\n\n    void hit() {\n        count = count + 1;\n    }\n\n    int total() {\n        return count;\n    }\n}"

    @Test
    fun theWriteEditorStartsEmptyAboveTheReadOnlyMain() {
        val code = open(Phase.WRITE).state.value.code!!
        val frame = code.frame!!
        // Nothing above the learner's classes; below them a blank line and the generated Main with the example's driver.
        assertEquals("", frame.header)
        assertTrue(frame.footer.startsWith("\npublic class Main {\n    public static void main(String[] args) {\n        Tally t = new Tally();"))
        assertTrue(frame.footer.endsWith("    }\n}"))
        assertEquals(1, frame.firstLineNumber)
        assertEquals(0, frame.indent)
        assertEquals("", code.start.text)
        // The prompt names the class and its methods and shows no header; the example is named by its test.
        assertEquals(ExampleUi("three hits", "3"), code.example)
        assertTrue(code.task.none { "void hit" in it || "int total" in it })
    }

    @Test
    fun theFixEditorStartsWithTheBuggyClassAndTheDriverOfTheFirstTest() {
        val code = open(Phase.FIX).state.value.code!!
        val frame = code.frame!!
        assertEquals("", frame.header)
        assertTrue("s.add(5);" in frame.footer)
        assertEquals(1, frame.firstLineNumber)
        assertTrue(code.start.text.startsWith("class Score {"))
    }

    @Test
    fun aRightSolutionPassesTheLessonAndTheDonePageShowsTheClassesFirst() {
        val lesson = open(Phase.WRITE)
        lesson.runCode(solution)
        assertEquals(LessonProgressEntity.PASSED, row().state)
        assertEquals(Phase.DONE, lesson.state.value.shown)
        val done = lesson.state.value.done!!
        assertTrue(done.yours!!.source.startsWith("class Tally {\n    int count = 0;\n"))
        assertEquals(1..11, done.yours!!.editableLines)
        assertNotNull(done.solution)
    }

    private fun told(code: String): String {
        val lesson = open(Phase.WRITE)
        lesson.runCode(code)
        val shown = lesson.state.value.code!!
        // The classes did not fit the tests: no result page, no failed attempt, and the reason.
        assertNull(shown.result)
        assertEquals(0, row().failedWriteRuns)
        return shown.rejectedWhy!!
    }

    @Test
    fun aClassWithoutTheMethodTheTestCallsIsToldThereIsNoMethodWithThatName() {
        assertEquals(
            "three hits needs a method that your class does not have. Check the name of the method and which class it is in.",
            told("class Tally {\n    int count = 0;\n\n    void hit() {\n        count = count + 1;\n    }\n\n    int sum() {\n        return count;\n    }\n}"),
        )
    }

    @Test
    fun aClassWithAnotherNameIsToldItWasNotFound() {
        assertEquals(
            "three hits needs a class that was not found. Check the name of your class.",
            told(solution.replace("Tally", "Counter")),
        )
    }

    @Test
    fun aWrongAnswerIsReplayedOnTheLearnersOwnClasses() {
        val lesson = open(Phase.WRITE)
        // One count for the whole class: a mutant of the lesson, which only the test with two Tallies catches.
        lesson.runCode(solution.replace("int count", "static int count"))
        val result = lesson.state.value.code!!.result!!
        assertFalse(result.passed)
        assertEquals("With static there is one count for the whole class. Each Tally needs a count of its own.", result.why)
        assertEquals(1, row().failedWriteRuns)
        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        // The learner's classes, with the driver of the test that failed, in the assembled program; the learner's lines are 1 to 11.
        assertTrue("static int count = 0;" in replay.player.trace.source)
        assertEquals(1..11, replay.player.editableLines)
    }

    @Test
    fun theFixIsSolvedByChangingTheFieldInsteadOfANewVariable() {
        val lesson = open(Phase.FIX)
        lesson.runCode("class Score {\n    int points = 0;\n\n    void add(int n) {\n        this.points = this.points + n;\n    }\n}")
        val result = lesson.state.value.code!!.result!!
        assertTrue(result.passed)
        assertEquals("int points made a new variable inside add, and it was gone when add ended. The field must be changed.", result.bugWhy)
    }
}
