package com.javavisual.app.ui.lesson

import com.javavisual.app.ProgressStore
import com.javavisual.app.assetLessons
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.testScope
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Phase
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Event
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gating inside a lesson, and every phase from the warm-up to Done, on the real Day 24 and Day 27. */
class LessonViewModelTest {
    private val day24 = "java-s02-l12"
    private val day27 = "java-s02-l15"
    private val store = ProgressStore()
    private val registry = buildRegistry()
    private val programs = Programs(registry)
    private val lessons = assetLessons()

    private fun open(lessonId: String = day24, unlockAll: Boolean = false) = LessonViewModel(
        lessonId, lessons, store.repository(unlockAll), programs, registry, Dispatchers.Unconfined,
        { language -> Grader(programs, lessons.genericFeedback(language)) }, testScope(), testScope(), store.clock,
    )

    /** A lesson opened in a verification build, on the phase asked for. */
    private fun openOn(phase: Phase, lessonId: String = day27) = open(lessonId, unlockAll = true).also { it.selectPhase(phase) }

    private fun LessonViewModel.predict() = state.value.predict!!

    private fun LessonViewModel.table() = state.value.trace!!

    /** The table of Day 27 filled in: `i`, `j` and `count` each time `count++` has run. */
    private val rightTable = listOf(
        listOf("1", "1", "1"), listOf("2", "1", "2"), listOf("2", "2", "3"),
        listOf("3", "1", "4"), listOf("3", "2", "5"), listOf("3", "3", "6"),
    )

    // ---- Predict ----

    /** Acceptance 1. */
    @Test
    fun aForeseenWrongChoiceIsExplainedAndReplayedAtItsStep() {
        val lesson = openOn(Phase.PREDICT)
        val predict = lesson.predict()
        assertEquals(0 to 3, predict.page to predict.count)
        assertEquals("p1", predict.itemId)
        assertEquals("What does this print?", predict.prompt)
        assertEquals(InputKind.CHOICE, predict.input)
        assertEquals(setOf("1\n12\n123", "111\n222\n333", "123\n123\n123", "1\n22\n333"), predict.options.toSet())
        // The code is the assembled program: the item's six lines are lines 3 to 8.
        assertEquals(3..8, predict.code!!.editableLines)
        assertTrue(predict.code!!.tokens.isNotEmpty())

        lesson.submitPredict("1\n12\n123")
        val feedback = lesson.state.value.feedback!!
        assertEquals("That is not what this program prints.", feedback.headline)
        assertEquals("That would be print(j). This prints i, and i stays the same for a whole row.", feedback.why)
        assertTrue(feedback.canReplay)
        assertNull(lesson.state.value.replay)

        lesson.openReplay()
        assertNull(lesson.state.value.feedback)
        val replay = lesson.state.value.replay!!
        // The step that prints the second 2: the output so far is 1, a line break, 2, 2.
        val step = replay.player.step
        assertEquals(5, step.line)
        assertEquals("1\n22", replay.player.trace.stdout.substring(0, step.outLen))
        assertEquals(feedback.why, replay.why)
        assertEquals(2, replay.viz.size)
        // Colors and a dimmed wrapper, as in Watch.
        assertEquals(3..8, replay.player.editableLines)
        assertTrue(replay.player.tokens.isNotEmpty())
        // Back and forward work.
        val at = replay.player.stepIndex
        replay.player.back()
        assertEquals(at - 1, replay.player.stepIndex)
        replay.player.forward()
        replay.player.forward()
        assertEquals(at + 1, replay.player.stepIndex)

        lesson.closeReplay()
        assertNull(lesson.state.value.replay)
        assertEquals("p1", lesson.predict().itemId)

        val attempt = store.attempts.rows.value.single()
        assertEquals(listOf("PREDICT", "p1", "1\n12\n123", false, "p1.wrong1"), listOf(attempt.phase, attempt.itemId, attempt.answer, attempt.correct, attempt.misconceptionId))
        assertEquals(at, attempt.replayStep)
        val item = store.items.rows.value.single()
        assertEquals(1 to false, item.attempts to item.done)
    }

    /** Acceptance 2, with M18: a right answer stays on screen, marked, until Next. */
    @Test
    fun theRightAnswerMarksTheItemDoneAndNextBringsTheNextOne() {
        val lesson = openOn(Phase.PREDICT)
        lesson.submitPredict("1\n22\n333")
        assertNull(lesson.state.value.feedback)
        assertEquals(0, lesson.predict().page)
        assertEquals("1\n22\n333", lesson.predict().solved)
        // Stored the moment it was answered, before Next.
        assertTrue(store.items.rows.value.single { it.itemId == "p1" }.done)
        assertTrue(store.attempts.rows.value.single().correct)
        lesson.nextQuestion()
        assertEquals(1, lesson.predict().page)
        assertEquals("p2", lesson.predict().itemId)
        assertEquals(InputKind.TEXT, lesson.predict().input)
        assertNull("a new question starts with nothing marked", lesson.predict().solved)

        // An answer the lesson did not foresee still gets a replay, without a reason.
        lesson.submitPredict("7")
        val feedback = lesson.state.value.feedback!!
        assertEquals("That is not how many times it runs.", feedback.headline)
        assertNull(feedback.why)
        assertTrue(feedback.canReplay)
        lesson.dismissFeedback()
        assertNull(lesson.state.value.feedback)

        lesson.submitPredict(" 10 ")
        assertEquals(" 10 ", lesson.predict().solved)
        lesson.nextQuestion()
        assertEquals("p3", lesson.predict().itemId)
        assertEquals(InputKind.GRID, lesson.predict().input)
        assertNull(lesson.predict().solved)
    }

    /** M18 (a): the right answer is kept and locked; nothing more can be checked until Next. */
    @Test
    fun aQuestionAnsweredRightTakesNoOtherAnswer() {
        val lesson = openOn(Phase.PREDICT)
        lesson.submitPredict("1\n22\n333")
        lesson.submitPredict("111\n222\n333")
        assertNull(lesson.state.value.feedback)
        assertEquals("1\n22\n333", lesson.predict().solved)
        assertEquals(1, store.attempts.rows.value.size)
        assertEquals(1 to true, store.items.rows.value.single().let { it.attempts to it.done })
    }

    /** M18 (a): a wrong answer is as before: explained, nothing marked, the question stays open. */
    @Test
    fun aWrongAnswerMarksNothing() {
        val lesson = openOn(Phase.PREDICT)
        lesson.submitPredict("111\n222\n333")
        assertNotNull(lesson.state.value.feedback)
        assertNull(lesson.predict().solved)
        lesson.dismissFeedback()
        assertNull(lesson.predict().solved)
        lesson.submitPredict("1\n22\n333")
        assertEquals("1\n22\n333", lesson.predict().solved)
    }

    /** M18 (a), the M14 bug: any other page, and the same page seen again, starts with nothing marked. */
    @Test
    fun leavingAQuestionAnsweredRightForgetsTheMark() {
        val lesson = openOn(Phase.PREDICT)
        lesson.submitPredict("1\n22\n333")
        lesson.nextPage()
        assertEquals("p2", lesson.predict().itemId)
        assertNull(lesson.predict().solved)
        lesson.previousPage()
        assertEquals("p1", lesson.predict().itemId)
        assertNull(lesson.predict().solved)
        // Answered again, it is marked again.
        lesson.submitPredict("1\n22\n333")
        assertEquals("1\n22\n333", lesson.predict().solved)
        lesson.selectPhase(Phase.WATCH)
        lesson.selectPhase(Phase.PREDICT)
        assertNull(lesson.predict().solved)
    }

    /** M18 (a): closing the lesson before Next loses nothing. */
    @Test
    fun closingTheLessonBeforeNextLosesNothing() = runBlocking {
        val progress = store.repository()
        progress.start(day24, Phase.WATCH)
        progress.markPassed(day24)
        progress.start(day27, Phase.WATCH)
        progress.setPhase(day27, Phase.PREDICT)
        val first = open(day27)
        first.submitPredict("1\n22\n333")
        // The learner leaves without tapping Next.
        assertEquals("p2", open(day27).predict().itemId)
        val second = open(day27)
        second.submitPredict("10")
        second.nextQuestion()
        second.submitPredict("\n*\n**\n***")
        // The last answer completes Predict at once.
        assertEquals("TRACE", row(day27).currentPhase)
        assertEquals(Phase.TRACE, open(day27).state.value.shown)
    }

    /** Acceptance 3. */
    @Test
    fun aGridAnswerWithoutTheEmptyFirstLineIsToldAboutRowOne() {
        val lesson = openOn(Phase.PREDICT)
        lesson.nextPage()
        lesson.nextPage()
        assertEquals("p3", lesson.predict().itemId)
        lesson.submitPredict("*\n**\n***")
        val why = lesson.state.value.feedback!!.why!!
        assertTrue(why, why.startsWith("Row 1 is not skipped."))
        lesson.dismissFeedback()
        // The grid's text as typed: an empty line first. Blanks at the end do not count.
        lesson.submitPredict("\n*\n**\n***\n")
        assertNull(lesson.state.value.feedback)
        assertTrue(store.items.rows.value.single { it.itemId == "p3" }.done)
    }

    @Test
    fun questionsOpenInOrderAndTheLastRightAnswerCompletesPredict() = runBlocking {
        val progress = store.repository()
        progress.start(day24, Phase.WATCH)
        progress.markPassed(day24)
        progress.start(day27, Phase.WATCH)
        progress.setPhase(day27, Phase.PREDICT)
        val lesson = open(day27)
        assertEquals(Phase.PREDICT, lesson.state.value.shown)
        assertFalse(lesson.predict().canGoNext)
        lesson.nextPage()
        assertEquals("the next question is closed", 0, lesson.predict().page)

        lesson.submitPredict("1\n22\n333")
        assertEquals("p1", lesson.predict().itemId)
        assertTrue(lesson.predict().canGoNext)
        lesson.nextPage()
        lesson.submitPredict("10")
        assertEquals("PREDICT", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT), lesson.enabled())
        lesson.nextQuestion()

        lesson.submitPredict("\n*\n**\n***")
        assertEquals("TRACE", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT), lesson.complete())
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE), lesson.enabled())
        // The last question stays, marked; Next brings the closing page, not Trace.
        assertEquals("p3", lesson.predict().itemId)
        assertNotNull(lesson.predict().solved)
        lesson.nextQuestion()
        assertEquals(Phase.PREDICT, lesson.state.value.shown)
        assertTrue(lesson.predict().onClosing)
        assertTrue(lesson.predict().complete)
        assertTrue(lesson.predict().nextPhaseOpen)

        // Opened again: Trace is where the lesson is; Predict can be reopened and answered again.
        val again = open(day27)
        assertEquals(Phase.TRACE, again.state.value.shown)
        again.selectPhase(Phase.PREDICT)
        assertEquals(0, again.predict().page)
        again.submitPredict("111\n222\n333")
        assertNotNull(again.state.value.feedback)
        assertTrue(store.items.rows.value.single { it.itemId == "p1" }.done)
        assertEquals("TRACE", row(day27).currentPhase)
    }

    @Test
    fun aLessonOpensOnTheFirstQuestionNotDone() = runBlocking {
        val first = openOn(Phase.PREDICT)
        first.submitPredict("1\n22\n333")
        val again = openOn(Phase.PREDICT)
        assertEquals("p2", again.predict().itemId)
        assertNull(again.predict().solved)
    }

    // ---- Trace ----

    /** Acceptance 4. */
    @Test
    fun aWrongCellIsNamedWithItsColumnReminderAndReplayedAtItsRow() {
        val lesson = openOn(Phase.TRACE)
        val table = lesson.table()
        assertEquals("t1", table.itemId)
        assertEquals(listOf("i", "j", "count"), table.columns)
        assertEquals(6, table.cells.size)
        // Row 1 is already filled; every other cell is the learner's.
        assertEquals(listOf<String?>("1", "1", "1"), table.cells[0])
        assertTrue(table.cells.drop(1).all { row -> row.all { it == null } })
        assertEquals(3..9, table.code!!.editableLines)

        val wrongJ = rightTable.mapIndexed { r, row -> if (r == 2) listOf(row[0], "3", row[2]) else row }
        lesson.submitTrace(wrongJ)
        val feedback = lesson.state.value.feedback!!
        assertEquals("Row 3, column j is not right.", feedback.headline)
        assertEquals("j goes back to 1 each time i changes.", feedback.why)
        // No correct value is printed.
        assertFalse(feedback.headline.contains("2"))
        assertFalse(feedback.why!!.contains("2"))

        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        // Row 3 is the third time line 6 runs: count becomes 3.
        assertEquals(6, replay.player.step.line)
        assertEquals("count++ adds 1. count changes from 2 to 3.", replay.player.step.narration)
        assertEquals(3..9, replay.player.editableLines)
        lesson.closeReplay()

        val attempt = store.attempts.rows.value.single()
        assertEquals(listOf("TRACE", "t1", false), listOf(attempt.phase, attempt.itemId, attempt.correct))
        assertEquals("1,1,1\n2,1,2\n2,3,3\n3,1,4\n3,2,5\n3,3,6", attempt.answer)
        assertFalse(store.items.rows.value.single().done)
    }

    /** Acceptance 5. */
    @Test
    fun allCellsRightCompletesTraceAndOpensFix() = runBlocking {
        val progress = store.repository()
        progress.start(day24, Phase.WATCH)
        progress.markPassed(day24)
        progress.start(day27, Phase.WATCH)
        progress.setPhase(day27, Phase.TRACE)
        val lesson = open(day27)
        assertEquals(Phase.TRACE, lesson.state.value.shown)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE), lesson.enabled())

        // An empty table: the first cell the learner has to fill is the first wrong one.
        lesson.submitTrace(emptyList())
        assertEquals("Row 2, column i is not right.", lesson.state.value.feedback!!.headline)
        lesson.dismissFeedback()

        // What is typed over a given cell does not count, and blanks around a value do not either.
        lesson.submitTrace(rightTable.mapIndexed { r, row -> if (r == 0) listOf("9", "9", "9") else row.map { " $it " } })
        assertNull(lesson.state.value.feedback)
        assertTrue(store.items.rows.value.single().done)
        assertEquals("FIX", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE), lesson.complete())
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE, Phase.FIX), lesson.enabled())
        assertEquals(Phase.TRACE, lesson.state.value.shown)
        assertTrue(lesson.table().onClosing)
        assertTrue(lesson.table().nextPhaseOpen)

        lesson.selectPhase(Phase.FIX)
        assertEquals(Phase.FIX, lesson.state.value.shown)
        assertNull(lesson.state.value.trace)
    }

    @Test
    fun inAVerificationBuildItemsCompleteTheirPhaseButDoNotMoveTheLessonOn() {
        val lesson = openOn(Phase.TRACE)
        lesson.submitTrace(rightTable)
        assertTrue(lesson.table().onClosing)
        // Trace shows as complete because its table is done; the phase stored is still the first one.
        assertEquals(listOf(Phase.TRACE), lesson.complete())
        assertEquals("WARMUP", row(day27).currentPhase)
    }

    @Test
    fun leavingAPhaseClosesItsFeedbackAndReplay() {
        val lesson = openOn(Phase.PREDICT)
        lesson.submitPredict("111\n222\n333")
        lesson.openReplay()
        assertNotNull(lesson.state.value.replay)
        lesson.selectPhase(Phase.WATCH)
        assertNull(lesson.state.value.replay)
        assertNull(lesson.state.value.feedback)
        assertNull(lesson.state.value.predict)
    }

    // ---- Fix ----

    private fun LessonViewModel.code() = state.value.code!!

    private fun LessonViewModel.result() = state.value.code!!.result!!

    private fun lessonFile(lessonId: String) = runBlocking { lessons.lesson(lessonId) }

    /** The buggy code of Day 27 as the editor holds it, and the same with the fix of the acceptance check typed in. */
    private val buggy = lessonFile(day27).fix.code.joinToString("\n")
    private val repaired = buggy.replace("int j = i; j <= n", "int j = 1; j <= i")

    /** The reference solution of Day 27, which only tests may read before the lesson is passed. */
    private val solution = lessonFile(day27).write.solution.joinToString("\n")

    /** A lesson in a normal build, with the phases before [phase] behind it. */
    private fun openAt(phase: Phase, lessonId: String = day27): LessonViewModel {
        runBlocking {
            val progress = store.repository()
            if (lessonId == day27) {
                progress.start(day24, Phase.WATCH)
                progress.markPassed(day24)
            }
            progress.start(lessonId, Phase.WATCH)
            progress.setPhase(lessonId, phase)
        }
        return open(lessonId)
    }

    @Test
    fun fixOpensWithTheBuggyCodeInsideTheDimmedProgram() {
        val code = openOn(Phase.FIX).code()
        assertEquals(Phase.FIX, code.phase)
        assertEquals(listOf(lessonFile(day27).fix.story), code.task)
        assertNull(code.example)
        assertEquals(StartCode(0, buggy), code.start)
        assertTrue(code.canReset)
        assertNull(code.result)
        assertFalse(code.running)
        // The wrapper and the input of the first test are fixed lines; the learner's code starts on line 4.
        val frame = code.frame!!
        assertEquals("public class Main {\n    public static void main(String[] args) {\n        int n = 4;", frame.header)
        assertEquals("    }\n}", frame.footer)
        assertEquals(4, frame.firstLineNumber)
        assertEquals(8, frame.indent)
        assertTrue(frame.profile.symbolKeys.isNotEmpty())
    }

    /** Acceptance 1, first half. */
    @Test
    fun runningTheBuggyCodeShowsExpectedAndActualAndTheRunCanBeStepped() {
        val lesson = openOn(Phase.FIX)
        lesson.runCode(buggy)
        val result = lesson.result()
        assertFalse(result.passed)
        assertEquals(1, result.passedCount)
        // With one row the bug does not show. That edge test passed, so it is listed by its label only.
        assertEquals(
            listOf(TestRow("f1", null, "n = 4", false), TestRow("f2", null, "n = 3", false), TestRow("f3", "one row", null, true)),
            result.tests,
        )
        assertEquals("Line 1, position 2: expected the line to end, but your code printed \"*\".", result.headline)
        assertEquals("*\n**\n***\n****\n", result.expected)
        assertEquals("****\n***\n**\n*\n", result.actual)
        assertEquals(1 to 2, result.line to result.column)
        assertNull(result.bugWhy)
        assertTrue(result.canReplay)
        // The result is on the page itself, not in a sheet.
        assertNull(lesson.state.value.feedback)

        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        // The learner's own code with the first test around it: lines 4 to 9 are theirs.
        assertEquals(4..9, replay.player.editableLines)
        assertTrue(replay.player.tokens.isNotEmpty())
        assertTrue("int n = 4;" in replay.player.trace.source)
        // The step that printed the first wrong character: the second star of row 1.
        assertEquals(Event.Print("*"), replay.player.step.event)
        assertEquals("**", replay.player.trace.stdout.substring(0, replay.player.step.outLen))
        // The code is the one the lesson gave, so the lesson's own views fit it.
        assertEquals(lessonFile(day27).fix.viz, replay.viz)
        val at = replay.player.stepIndex
        replay.player.back()
        replay.player.first()
        assertEquals(0, replay.player.stepIndex)
        replay.player.seek(at)

        lesson.closeReplay()
        assertNull(lesson.state.value.replay)
        assertFalse("back on the result", lesson.result().passed)
        lesson.closeResult()
        assertNull(lesson.code().result)
        assertEquals(buggy, lesson.code().start.text)

        val attempt = store.attempts.rows.value.single()
        assertEquals(listOf("FIX", "fix", buggy, false, at), listOf(attempt.phase, attempt.itemId, attempt.answer, attempt.correct, attempt.replayStep))
        // Only failed runs of Write are counted, and item progress is for questions and tables.
        assertEquals(0, row(day27).failedWriteRuns)
        assertEquals(emptyList<Any>(), store.items.rows.value)
    }

    /** Acceptance 1, second half. */
    @Test
    fun theRepairedCodePassesAndTheBugIsExplained() {
        val lesson = openAt(Phase.FIX)
        assertEquals(Phase.FIX, lesson.state.value.shown)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE, Phase.FIX), lesson.enabled())
        lesson.selectPhase(Phase.WRITE)
        assertEquals("Write is closed until the fix passes", Phase.FIX, lesson.state.value.shown)

        lesson.runCode(buggy)
        assertEquals("FIX", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE), lesson.complete())
        lesson.closeResult()

        lesson.runCode(repaired)
        val result = lesson.result()
        assertTrue(result.passed)
        assertEquals(3, result.passedCount)
        assertEquals(lessonFile(day27).fix.bugWhy, result.bugWhy)
        assertNull(result.headline)
        assertNull(result.expected)
        assertFalse(result.canReplay)
        assertTrue(result.nextPhaseOpen)
        // Fix is complete and Write is open. The learner stays where they are.
        assertEquals("WRITE", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE, Phase.FIX), lesson.complete())
        assertEquals(LessonViewModel.STEPPER, lesson.enabled())
        assertEquals(Phase.FIX, lesson.state.value.shown)
        // Fixing the bug does not pass the lesson.
        assertEquals(LessonProgressEntity.IN_PROGRESS, row(day27).state)
        assertNull(lesson.state.value.done)
        assertEquals(listOf(false, true), store.attempts.rows.value.map { it.correct })

        lesson.selectPhase(Phase.WRITE)
        assertEquals(Phase.WRITE, lesson.code().phase)
    }

    @Test
    fun aChangedBuggyProgramIsReplayedWithViewsPickedForIt() {
        val lesson = openOn(Phase.FIX)
        // Still wrong, and no longer the code the lesson's views were made for.
        lesson.runCode(buggy.replace("int j = i; j <= n", "int j = 1; j <= n"))
        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        assertTrue(replay.viz.isNotEmpty())
        assertTrue("int j = 1; j <= n" in replay.player.trace.source)
        // A verification build shows Fix as complete once its tests pass; the stored phase does not move.
        lesson.closeReplay()
        lesson.closeResult()
        lesson.runCode(repaired)
        assertEquals(listOf(Phase.FIX), lesson.complete())
        assertEquals("WARMUP", row(day27).currentPhase)
    }

    @Test
    fun resetBringsBackTheCodeThatWasGiven() {
        val lesson = openOn(Phase.FIX)
        lesson.onCodeEdited("int x = 1;")
        lesson.saveDrafts()
        assertEquals("int x = 1;", store.drafts.rows.value.single().code)

        lesson.resetCode()
        // A new serial: the editor starts again.
        assertEquals(StartCode(1, buggy), lesson.code().start)
        assertEquals(buggy, store.drafts.rows.value.single().code)
        // Write has nothing to go back to.
        lesson.selectPhase(Phase.WRITE)
        lesson.onCodeEdited("int y = 2;")
        lesson.resetCode()
        assertEquals(0, lesson.code().start.serial)
        assertFalse(lesson.code().canReset)
    }

    // ---- Write ----

    /** Acceptance 2. */
    @Test
    fun writeOpensEmptyInsideTheDimmedProgramWithTheExampleInTheTask() {
        val code = openOn(Phase.WRITE).code()
        assertEquals(Phase.WRITE, code.phase)
        assertEquals(lessonFile(day27).write.prompt, code.task)
        assertEquals(StartCode(0, ""), code.start)
        assertFalse(code.canReset)
        val frame = code.frame!!
        assertEquals("public class Main {\n    public static void main(String[] args) {\n        int n = 3;", frame.header)
        assertEquals("    }\n}", frame.footer)
        assertEquals(4, frame.firstLineNumber)
        assertEquals(8, frame.indent)
        // The example test, with what the reference prints for it. The solution itself is nowhere in the state.
        assertEquals(ExampleUi("n = 3", "1\n1 2\n1 2 3"), code.example)
        assertFalse(solution in lessonStateText(openOn(Phase.WRITE)))
    }

    /** Everything a screen could show: the whole state, as text. */
    private fun lessonStateText(lesson: LessonViewModel) = lesson.state.value.toString()

    /** Acceptance 3. */
    @Test
    fun theInnerLimitMistakeIsExplainedAndReplayedOnTheLearnersOwnCode() {
        val lesson = openOn(Phase.WRITE)
        val wrong = solution.replace("j <= i", "j <= n")
        lesson.runCode(wrong)
        val result = lesson.result()
        assertFalse(result.passed)
        assertEquals(2, result.passedCount)
        assertEquals("Every row shows all n numbers. The inner limit must be i, the row number.", result.why)
        assertEquals("Line 1, position 3: expected the line to end, but your code printed \"2\".", result.headline)
        assertEquals("1 \n1 2 \n1 2 3 \n", result.expected)
        assertEquals("1 2 3 \n1 2 3 \n1 2 3 \n", result.actual)
        assertEquals(1 to 3, result.line to result.column)
        assertNull(result.bugWhy)

        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        assertEquals(result.why, replay.why)
        // Their own code, on the example test, at the step that printed the first wrong character.
        assertTrue("j <= n" in replay.player.trace.source)
        assertTrue("int n = 3;" in replay.player.trace.source)
        assertEquals(4..9, replay.player.editableLines)
        assertEquals(Event.Print("2 "), replay.player.step.event)
        assertEquals("1 2 ", replay.player.trace.stdout.substring(0, replay.player.step.outLen))
        assertTrue(replay.viz.isNotEmpty())
        lesson.closeReplay()

        // A failed run: counted, stored, and the lesson is not passed.
        assertEquals(1, row(day27).failedWriteRuns)
        assertEquals(LessonProgressEntity.IN_PROGRESS, row(day27).state)
        val attempt = store.attempts.rows.value.single()
        assertEquals(listOf("WRITE", "write", wrong, false, "inner-limit-n"), listOf(attempt.phase, attempt.itemId, attempt.answer, attempt.correct, attempt.misconceptionId))
        assertEquals(Phase.WRITE, lesson.state.value.shown)
    }

    /** Acceptance 4. */
    @Test
    fun anEndlessLoopIsStoppedAndNamed() {
        val lesson = openOn(Phase.WRITE)
        lesson.runCode(solution.replace("j++", ""))
        val result = lesson.result()
        assertFalse(result.passed)
        assertEquals("The program did not stop.", result.headline)
        assertEquals("j <= i never becomes false. Nothing in the loop changes it.", result.why)
        // Nothing to compare: the run never got to the end of its output.
        assertNull(result.expected)
        assertTrue(result.canReplay)
        assertFalse(lesson.code().running)
        lesson.openReplay()
        val position = lesson.state.value.replay!!.player.step.frames.last().loops.last()
        assertEquals("the third round of the inner loop", 5 to 3, position.loopLine to position.iteration)
        assertEquals(1, row(day27).failedWriteRuns)
    }

    /** Acceptance 5. */
    @Test
    fun aProgramThatCannotRunBringsItsDiagnosticsAndCountsForNothing() {
        val lesson = openOn(Phase.WRITE)
        val scanner = "java.util.Scanner in = new java.util.Scanner(System.in);\n$solution"
        lesson.runCode(scanner)
        val code = lesson.code()
        assertNull("no result page", code.result)
        assertTrue(code.diagnostics.isNotEmpty())
        assertTrue(code.diagnostics.all { it.kind == DiagnosticKind.UNSUPPORTED })
        assertEquals("Not supported yet: Scanner (keyboard input).", code.diagnostics[0].message)
        // The line is the one the editor shows: the first line of the learner's code is line 4.
        assertEquals(4, code.diagnostics[0].span.startLine)
        assertEquals(0, row(day27).failedWriteRuns)
        assertEquals(emptyList<Any>(), store.attempts.rows.value)
        assertFalse(code.running)

        // A real mistake is not counted either: nothing ran.
        lesson.runCode(solution.replace("System.out.println();", "System.out.println()"))
        assertEquals("S001", lesson.code().diagnostics.single().code)
        assertEquals(0, row(day27).failedWriteRuns)
        // The next edit takes the messages away.
        lesson.onCodeEdited(solution)
        assertEquals(emptyList<Any>(), lesson.code().diagnostics)
    }

    /** Acceptance 6. */
    @Test
    fun anEdgeTestGoesByItsLabelUntilItFails() {
        val lesson = openOn(Phase.WRITE)
        lesson.runCode(solution.replace("j <= i", "j <= n"))
        assertEquals(
            listOf(
                TestRow("t1", null, "n = 3", false),
                TestRow("t2", null, "n = 5", false),
                TestRow("t3", "one row", null, true),
                TestRow("t4", "zero rows prints nothing", null, true),
                // This one failed: its input is shown.
                TestRow("t5", "two-digit numbers", "n = 10", false),
            ),
            lesson.result().tests,
        )
        lesson.closeResult()
        // Right for every n but 3. The edge test that failed before keeps its input; the others still hide theirs.
        lesson.runCode("if (n != 3) {\n$solution\n}")
        assertEquals(
            listOf(
                TestRow("t1", null, "n = 3", false),
                TestRow("t2", null, "n = 5", true),
                TestRow("t3", "one row", null, true),
                TestRow("t4", "zero rows prints nothing", null, true),
                TestRow("t5", "two-digit numbers", "n = 10", true),
            ),
            lesson.result().tests,
        )
        assertEquals(2, row(day27).failedWriteRuns)
    }

    /** Acceptance 7. */
    @Test
    fun whatIsTypedIsStillThereWhenTheLessonIsOpenedAgain() {
        val first = openOn(Phase.WRITE)
        first.saveDrafts()
        assertEquals("an untouched editor stores nothing", emptyList<Any>(), store.drafts.rows.value)
        first.onCodeEdited("for (int i = 1;")
        first.onCodeEdited("for (int i = 1; i <= n; i++) {")
        // Leaving the phase stores the text without waiting for the pause.
        first.selectPhase(Phase.FIX)
        val draft = store.drafts.rows.value.single()
        assertEquals(listOf(day27, "WRITE", "for (int i = 1; i <= n; i++) {"), listOf(draft.lessonId, draft.phase, draft.code))
        // Coming back in the same visit shows it too.
        first.selectPhase(Phase.WRITE)
        assertEquals("for (int i = 1; i <= n; i++) {", first.code().start.text)

        val again = openOn(Phase.WRITE)
        assertEquals(StartCode(0, "for (int i = 1; i <= n; i++) {"), again.code().start)
        // Fix has its own draft.
        again.selectPhase(Phase.FIX)
        assertEquals(buggy, again.code().start.text)
        again.onCodeEdited(repaired)
        again.saveDrafts()
        assertEquals(setOf("WRITE", "FIX"), store.drafts.rows.value.map { it.phase }.toSet())
        val third = openOn(Phase.FIX)
        assertEquals(repaired, third.code().start.text)
    }

    @Test
    fun runningTheTestsStoresTheCodeFirst() {
        val lesson = openOn(Phase.WRITE)
        lesson.runCode("int x = n;")
        assertEquals("int x = n;", store.drafts.rows.value.single().code)
        assertFalse(lesson.result().passed)
    }

    /** Acceptance 8. */
    @Test
    fun theCorrectSolutionPassesTheLessonAndUnlocksTheNextOne() = runBlocking {
        val lesson = openAt(Phase.WRITE, day24)
        assertEquals(Phase.WRITE, lesson.state.value.shown)
        val course = lessons.course(LanguageId.JAVA)
        assertEquals(LessonState.LOCKED, store.repository().lessonStates(course).first()[day27])

        lesson.runCode(lessonFile(day24).write.solution.joinToString("\n"))
        assertEquals(LessonProgressEntity.PASSED, row(day24).state)
        assertEquals("DONE", row(day24).currentPhase)
        assertNotNull(row(day24).passedAt)
        assertEquals(0, row(day24).failedWriteRuns)
        assertTrue(store.attempts.rows.value.single().correct)
        // The Done page, with the way to the next lesson.
        assertEquals(Phase.DONE, lesson.state.value.shown)
        assertNull(lesson.state.value.code)
        assertEquals(NextLesson(day27, 27, "The inner limit can be the outer counter"), lesson.state.value.done!!.next)
        assertEquals(LessonViewModel.STEPPER, lesson.complete())
        assertEquals(LessonViewModel.STEPPER, lesson.enabled())
        assertEquals(LessonState.AVAILABLE, store.repository().lessonStates(course).first()[day27])
        assertFalse(open(day27).state.value.locked)

        // Opened again, a passed lesson shows its Done page; every phase can be reopened from there.
        val again = open(day24)
        assertEquals(Phase.DONE, again.state.value.shown)
        assertNotNull(again.state.value.done)
        again.selectPhase(Phase.WRITE)
        assertEquals(lessonFile(day24).write.solution.joinToString("\n"), again.code().start.text)
        again.selectPhase(Phase.WATCH)
        assertNotNull(again.state.value.watch)
    }

    @Test
    fun theLastLessonOfTheCourseHasNoNextLesson() {
        val lesson = openAt(Phase.WRITE)
        lesson.runCode(solution)
        assertEquals(LessonProgressEntity.PASSED, row(day27).state)
        assertNull(lesson.state.value.done!!.next)
    }

    @Test
    fun onlyWritePassingEveryTestPassesALesson() {
        val lesson = openAt(Phase.WRITE)
        // Almost: right for every test but one.
        lesson.runCode("if (n != 10) {\n$solution\n}")
        assertEquals(4, lesson.result().passedCount)
        assertEquals(LessonProgressEntity.IN_PROGRESS, row(day27).state)
        assertEquals("WRITE", row(day27).currentPhase)
        assertNull(lesson.state.value.done)
        assertFalse(lesson.complete().contains(Phase.WRITE))
        // Nothing the learner can select leads past it.
        lesson.selectPhase(Phase.DONE)
        assertEquals(Phase.WRITE, lesson.state.value.shown)
        lesson.closeResult()
        // As many tries as it takes.
        repeat(3) {
            lesson.runCode("int x = n;")
            lesson.closeResult()
        }
        assertEquals(4, row(day27).failedWriteRuns)
        lesson.runCode(solution)
        assertEquals(LessonProgressEntity.PASSED, row(day27).state)
    }

    @Test
    fun aVerificationBuildPassesTheLessonOnlyThroughItsTestsToo() {
        val lesson = openOn(Phase.WRITE)
        assertEquals(LessonProgressEntity.IN_PROGRESS, row(day27).state)
        lesson.runCode(solution)
        assertEquals(LessonProgressEntity.PASSED, row(day27).state)
        assertEquals(Phase.DONE, lesson.state.value.shown)
    }

    @Test
    fun leavingAPhaseClosesItsResultAndReplay() {
        val lesson = openOn(Phase.WRITE)
        lesson.runCode(solution.replace("j <= i", "j <= n"))
        lesson.openReplay()
        assertNotNull(lesson.state.value.replay)
        lesson.selectPhase(Phase.FIX)
        assertNull(lesson.state.value.replay)
        assertNull(lesson.code().result)
        lesson.selectPhase(Phase.WRITE)
        assertNull(lesson.code().result)
        // The code is still the one that was run.
        assertEquals(solution.replace("j <= i", "j <= n"), lesson.code().start.text)
    }

    private fun LessonViewModel.enabled() = state.value.phases.filter { it.enabled }.map { it.phase }

    private fun LessonViewModel.complete() = state.value.phases.filter { it.complete }.map { it.phase }

    private fun LessonViewModel.watch() = state.value.watch!!

    /** Steps the segment on screen to its last step, as the player reports it. */
    private fun LessonViewModel.watchToEnd() {
        val run = watch().run!!
        run.player.last()
        onSegmentEnd(run.segmentId)
    }

    private fun row(lessonId: String = day24): LessonProgressEntity = store.lessons.rows.value.getValue(lessonId)

    // ---- The stepper ----

    @Test
    fun aNewLessonShowsFivePhasesAndOnlyWatchIsOpen() {
        val lesson = open()
        val state = lesson.state.value
        assertTrue(state.loaded)
        assertEquals(24, state.day)
        assertEquals("A loop inside a loop", state.title)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE, Phase.FIX, Phase.WRITE), state.phases.map { it.phase })
        assertEquals(listOf(Phase.WATCH), lesson.enabled())
        assertEquals(emptyList<Phase>(), lesson.complete())
        assertEquals(Phase.WATCH, state.shown)
        // Opening a lesson starts it.
        assertEquals(LessonProgressEntity.IN_PROGRESS, row().state)
        assertEquals("WATCH", row().currentPhase)
    }

    @Test
    fun aPhaseThatIsNotOpenCannotBeSelected() {
        val lesson = open()
        for (phase in listOf(Phase.PREDICT, Phase.TRACE, Phase.FIX, Phase.WRITE, Phase.DONE, Phase.WARMUP)) {
            lesson.selectPhase(phase)
            assertEquals(Phase.WATCH, lesson.state.value.shown)
        }
        assertEquals("WATCH", row().currentPhase)
    }

    @Test
    fun theRuleForOpenAndCompletePhases() {
        fun enabled(current: Phase, passed: Boolean = false, unlockAll: Boolean = false) =
            LessonViewModel.STEPPER.filter { LessonViewModel.phaseEnabled(it, current, passed, unlockAll) }
        assertEquals(listOf(Phase.WATCH), enabled(Phase.WATCH))
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE), enabled(Phase.TRACE))
        assertEquals(LessonViewModel.STEPPER, enabled(Phase.WATCH, passed = true))
        assertEquals(LessonViewModel.STEPPER, enabled(Phase.WATCH, unlockAll = true))
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT), LessonViewModel.STEPPER.filter { LessonViewModel.phaseComplete(it, Phase.TRACE, false) })
        // A verification build opens phases; it does not call them complete.
        assertEquals(emptyList<Phase>(), LessonViewModel.STEPPER.filter { LessonViewModel.phaseComplete(it, Phase.WATCH, false) })
        assertEquals(LessonViewModel.STEPPER, LessonViewModel.STEPPER.filter { LessonViewModel.phaseComplete(it, Phase.DONE, true) })
    }

    // ---- Watch ----

    @Test
    fun theFirstSegmentIsRunWithItsNotesAndItsWrapperDimmed() {
        val watch = open().watch()
        assertEquals(0, watch.page)
        assertEquals(3, watch.segmentCount)
        assertEquals("3 outer rounds, 2 inner steps in each", watch.title)
        assertFalse(watch.canGoNext)
        assertFalse(watch.complete)
        val run = watch.run!!
        assertEquals("w1", run.segmentId)
        assertEquals(2, run.viz.size)
        // The lesson's five lines of code are lines 3 to 7; the two lines above and the two braces below are the wrapper.
        assertEquals(3..7, run.player.editableLines)
        assertTrue(run.player.tokens.isNotEmpty())
        assertEquals(0, run.player.stepIndex)
        // Each note sits on the step its StepRef names.
        assertEquals(3, run.notes.size)
        val trace = run.player.trace
        assertEquals(listOf(4, 4, 3), run.notes.map { trace.steps[it.stepIndex].line })
        assertTrue(run.notes.zipWithNext().all { (a, b) -> a.stepIndex < b.stepIndex })
        assertEquals("3 outer rounds, each with 2 inner steps: 6 pairs.", run.notes.last().text)
    }

    @Test
    fun aSegmentOpensWhenTheOneBeforeItHasBeenSteppedToItsEnd() {
        val lesson = open()
        lesson.nextPage()
        assertEquals("the next segment is closed", 0, lesson.watch().page)

        lesson.watchToEnd()
        assertEquals("w1", row().watchedSegments)
        assertTrue(lesson.watch().canGoNext)
        assertEquals(listOf(Phase.WATCH), lesson.enabled())

        lesson.nextPage()
        assertEquals(1, lesson.watch().page)
        assertEquals("w2", lesson.watch().run!!.segmentId)
        assertFalse(lesson.watch().canGoNext)
        lesson.nextPage()
        assertEquals(1, lesson.watch().page)

        lesson.previousPage()
        assertEquals("w1", lesson.watch().run!!.segmentId)
        assertTrue(lesson.watch().canGoNext)
        lesson.previousPage()
        assertEquals(0, lesson.watch().page)
    }

    @Test
    fun afterTheLastSegmentTheTakeawaysOpenAndWatchIsComplete() {
        val lesson = open()
        lesson.watchToEnd()
        lesson.nextPage()
        lesson.watchToEnd()
        lesson.nextPage()
        assertEquals("w3", lesson.watch().run!!.segmentId)
        assertEquals("WATCH", row().currentPhase)
        assertFalse(lesson.watch().canGoNext)

        lesson.watchToEnd()
        assertEquals("w1,w2,w3", row().watchedSegments)
        assertEquals("PREDICT", row().currentPhase)
        assertEquals(listOf(Phase.WATCH), lesson.complete())
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT), lesson.enabled())
        // The learner is not moved: the last step of the last segment stays on screen.
        assertEquals(Phase.WATCH, lesson.state.value.shown)
        assertEquals(2, lesson.watch().page)
        assertTrue(lesson.watch().complete)
        assertTrue(lesson.watch().canGoNext)

        lesson.nextPage()
        assertTrue(lesson.watch().onTakeaways)
        assertNull(lesson.watch().run)
        assertEquals(3, lesson.watch().takeaways.size)
        assertFalse(lesson.watch().canGoNext)

        lesson.selectPhase(Phase.PREDICT)
        assertEquals(Phase.PREDICT, lesson.state.value.shown)
        assertNull(lesson.state.value.watch)
        lesson.selectPhase(Phase.TRACE)
        assertEquals(Phase.PREDICT, lesson.state.value.shown)
    }

    @Test
    fun watchingASegmentAgainChangesNothing() = runBlocking {
        val lesson = open()
        lesson.watchToEnd()
        val before = row()
        lesson.watchToEnd()
        assertEquals(before, row())
    }

    /** Acceptance 4: close the app and reopen. */
    @Test
    fun progressIsStillThereWhenTheLessonIsOpenedAgain() {
        val first = open()
        first.watchToEnd()
        // Half way: the lesson opens on the first segment not yet watched.
        val half = open()
        assertEquals(1, half.watch().page)
        assertEquals(listOf(Phase.WATCH), half.enabled())
        half.watchToEnd()
        half.nextPage()
        half.watchToEnd()

        val again = open()
        assertEquals(listOf(Phase.WATCH), again.complete())
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT), again.enabled())
        assertEquals(Phase.PREDICT, again.state.value.shown)
        // Watch can always be reopened, with every segment and the takeaways open.
        again.selectPhase(Phase.WATCH)
        assertEquals(0, again.watch().page)
        assertNotNull(again.watch().run)
        assertTrue(again.watch().complete)
        again.nextPage()
        again.nextPage()
        again.nextPage()
        assertTrue(again.watch().onTakeaways)
        assertEquals("PREDICT", row().currentPhase)
    }

    // ---- Locked lessons and verification builds ----

    @Test
    fun aLockedLessonDoesNotOpenAndNothingIsStored() {
        val lesson = open(day27)
        assertTrue(lesson.state.value.locked)
        assertEquals(emptyList<PhaseTab>(), lesson.state.value.phases)
        assertNull(lesson.state.value.watch)
        lesson.selectPhase(Phase.WATCH)
        assertTrue(lesson.state.value.locked)
        assertEquals(emptyMap<String, LessonProgressEntity>(), store.lessons.rows.value)
    }

    @Test
    fun day27OpensOnceDay24IsPassed() = runBlocking {
        val progress = store.repository()
        progress.start(day24, Phase.WATCH)
        progress.markPassed(day24)
        val lesson = open(day27)
        assertFalse(lesson.state.value.locked)
        assertEquals(27, lesson.state.value.day)
        // Day 27 has a warm-up: it comes first, and no phase of the stepper is open before it is answered.
        assertEquals(Phase.WARMUP, lesson.state.value.shown)
        assertEquals("WARMUP", row(day27).currentPhase)
        assertEquals(emptyList<Phase>(), lesson.enabled())
        // In the passed lesson every phase is open.
        assertEquals(LessonViewModel.STEPPER, open(day24).enabled())
        assertEquals(LessonViewModel.STEPPER, open(day24).complete())
    }

    @Test
    fun aVerificationBuildOpensEveryLessonPhaseAndSegment() {
        val lesson = open(day27, unlockAll = true)
        assertFalse(lesson.state.value.locked)
        assertEquals(LessonViewModel.STEPPER, lesson.enabled())
        assertEquals(emptyList<Phase>(), lesson.complete())
        lesson.selectPhase(Phase.WATCH)
        assertTrue(lesson.watch().canGoNext)
        lesson.nextPage()
        assertEquals(1, lesson.watch().page)
        lesson.selectPhase(Phase.WRITE)
        assertEquals(Phase.WRITE, lesson.state.value.shown)
        // Looking is not doing: nothing was watched, and the phase stored is still the first one.
        assertEquals("", row(day27).watchedSegments)
        assertEquals("WARMUP", row(day27).currentPhase)
    }

    // ---- M10: hints ----

    /** The Write phase of Day 27 after [failed] failed runs, in a normal build. */
    private fun writeAfter(failed: Int): LessonViewModel {
        val lesson = openAt(Phase.WRITE)
        repeat(failed) {
            lesson.runCode("int x = n;")
            lesson.closeResult()
        }
        return lesson
    }

    private fun LessonViewModel.hint() = code().hint!!

    /** Acceptance 1. */
    @Test
    fun theHintButtonCountsDownAndFailedRunsOpenTheHintsOneByOne() {
        val hints = lessonFile(day27).write.hints
        val lesson = writeAfter(0)
        assertEquals(HintUi(emptyList(), canWatch = false, runsToNext = 3), lesson.hint())
        assertFalse(lesson.hint().open)

        lesson.runCode("int x = n;")
        lesson.closeResult()
        assertEquals(2, lesson.hint().runsToNext)
        lesson.runCode("int x = n;")
        lesson.closeResult()
        assertEquals(1, lesson.hint().runsToNext)
        assertFalse(lesson.hint().open)

        lesson.runCode("int x = n;")
        lesson.closeResult()
        assertEquals(HintUi(hints.take(1), canWatch = false, runsToNext = 2), lesson.hint())
        assertTrue(lesson.hint().open)
    }

    @Test
    fun fiveFailedRunsOpenHintTwoAndSevenOpenTheCorrectRun() {
        val hints = lessonFile(day27).write.hints
        assertEquals(HintUi(hints.take(1), canWatch = false, runsToNext = 1), writeAfter(4).hint())
        // The same lesson, counted on: the number is stored, so it is still there when the lesson is opened again.
        val five = open(day27)
        five.runCode("int x = n;")
        five.closeResult()
        assertEquals(HintUi(hints, canWatch = false, runsToNext = 2), five.hint())
        five.runCode("int x = n;")
        five.closeResult()
        five.runCode("int x = n;")
        five.closeResult()
        assertEquals(7, row(day27).failedWriteRuns)
        assertEquals(HintUi(hints, canWatch = true, runsToNext = null), five.hint())
    }

    @Test
    fun aRejectedProgramOpensNoHint() {
        val lesson = writeAfter(2)
        repeat(5) { lesson.runCode("int x = n") }
        assertEquals(2, row(day27).failedWriteRuns)
        assertEquals(1, lesson.hint().runsToNext)
    }

    @Test
    fun onlyWriteHasHints() {
        assertNull(openOn(Phase.FIX).code().hint)
    }

    /** Acceptance 1, the last part. */
    @Test
    fun hintThreePlaysTheSolutionOnTheFailingTestWithItsSourceHidden() {
        val lesson = writeAfter(6)
        // Not open yet: nothing happens.
        lesson.openHintRun()
        assertNull(lesson.state.value.replay)

        // Wrong only for n = 10: the edge test "two-digit numbers" is the one that fails.
        lesson.runCode("if (n != 10) {\n$solution\n}")
        lesson.closeResult()
        assertTrue(lesson.hint().canWatch)
        lesson.openHintRun()
        val replay = lesson.state.value.replay!!
        assertTrue(replay.hideSource)
        assertEquals("n = 10", replay.correctRunOf)
        assertEquals(0, replay.player.stepIndex)
        assertEquals(lessonFile(day27).write.viz, replay.viz)
        // A correct run of that test: ten rows.
        assertEquals(10, replay.player.trace.stdout.lines().count { it.isNotEmpty() })
        assertTrue("int n = 10;" in replay.player.trace.source)
        // It steps both ways like any replay.
        replay.player.forward()
        replay.player.forward()
        replay.player.back()
        assertEquals(1, replay.player.stepIndex)

        lesson.closeReplay()
        assertNull(lesson.state.value.replay)
        assertEquals(Phase.WRITE, lesson.state.value.shown)
        // Watching is not passing.
        assertEquals(LessonProgressEntity.IN_PROGRESS, row(day27).state)
    }

    @Test
    fun withoutAFailedRunInThisVisitHintThreeRunsOnTheExampleTest() {
        writeAfter(7)
        val again = open(day27)
        again.openHintRun()
        assertEquals("n = 3", again.state.value.replay!!.correctRunOf)
    }

    // ---- M10: the solution is shown on the Done page and nowhere before ----

    /** Acceptance 2. */
    @Test
    fun theSolutionIsInNoStateBeforeTheLessonIsPassed() {
        // The solution as it is written, and as it stands inside a program.
        val inside = lessonFile(day27).write.solution.joinToString("\n") { "        $it" }
        fun shows(lesson: LessonViewModel) = lessonStateText(lesson).let { solution in it || inside in it }
        val lesson = writeAfter(7)
        assertFalse(shows(lesson))
        lesson.runCode(solution.replace("j <= i", "j <= n"))
        assertFalse(shows(lesson))
        lesson.closeResult()
        // Hint 3 runs the solution; its text is in the run, which the player hides, and in no other state.
        lesson.openHintRun()
        assertTrue(lesson.state.value.replay!!.hideSource)
        assertFalse(shows(lesson))
        lesson.closeReplay()
        for (phase in LessonViewModel.STEPPER) {
            lesson.selectPhase(phase)
            assertFalse(phase.name, shows(lesson))
        }
        assertNull(lesson.state.value.done)
    }

    /** Acceptance 2, after passing. */
    @Test
    fun theDonePageShowsTheLearnersCodeAndTheSolution() {
        val lesson = openAt(Phase.WRITE)
        // Another correct program than the lesson's: a while loop outside.
        val mine = "int i = 1;\nwhile (i <= n) {\n    for (int j = 1; j <= i; j++) {\n        System.out.print(j + \" \");\n    }\n    System.out.println();\n    i++;\n}"
        lesson.runCode(mine)
        assertEquals(LessonProgressEntity.PASSED, row(day27).state)
        val done = lesson.state.value.done!!
        val reference = lessonFile(day27).write.solution

        val yours = done.yours!!
        assertTrue("while (i <= n) {" in yours.source)
        // Inside the program of the example test, as the editor showed it: the code starts on line 4.
        assertTrue("int n = 3;" in yours.source)
        assertEquals(4..11, yours.editableLines)
        assertTrue(yours.tokens.isNotEmpty())

        val theirs = done.solution!!
        for (line in reference) assertTrue(line, line.trim() in theirs.source)
        assertEquals(4 until 4 + reference.size, theirs.editableLines)

        // What is in the editor afterwards does not change what passed.
        lesson.selectPhase(Phase.WRITE)
        lesson.onCodeEdited("int broken = n;")
        lesson.saveDrafts()
        val again = open(day27).state.value.done!!
        assertEquals(yours.source, again.yours!!.source)
        assertEquals(theirs.source, again.solution!!.source)
    }

    // ---- M10: a program that does not fit the tests ----

    @Test
    fun aRejectionWithNoRuleBehindItHasNoReason() {
        val lesson = openOn(Phase.WRITE)
        lesson.runCode("int x = n")
        assertEquals("S001", lesson.code().diagnostics.single().code)
        assertNull(lesson.code().rejectedWhy)
    }

    // ---- M10: the warm-up ----

    private fun LessonViewModel.warmup() = state.value.warmup!!

    /** Day 27 in a normal build, opened for the first time. */
    private fun openFresh(): LessonViewModel {
        runBlocking {
            val progress = store.repository()
            progress.start(day24, Phase.WATCH)
            progress.markPassed(day24)
        }
        return open(day27)
    }

    /** The question Day 27 warms up with, and its right answer, from a run of its program. */
    private val warmupRef = lessonFile(day27).warmup!!
    private val warmupItem = lessonFile(warmupRef.lesson).predict.single { it.id == warmupRef.item }
    private val warmupAnswer: String = (programs.run(LanguageId.JAVA, warmupItem.program) as RunResult.Ran).trace.let { predictAnswer(warmupItem, it) }

    /** Acceptance 3: the question. */
    @Test
    fun aLessonWithAWarmupStartsWithAQuestionFromTheEarlierLesson() {
        val lesson = openFresh()
        assertEquals(Phase.WARMUP, lesson.state.value.shown)
        assertNull(lesson.state.value.watch)
        val warmup = lesson.warmup()
        assertEquals(24, warmup.sourceDay)
        assertEquals(warmupItem.id, warmup.itemId)
        assertEquals(warmupItem.prompt, warmup.prompt)
        assertEquals(warmupItem.input, warmup.input)
        assertNotNull(warmup.code)
        assertFalse(warmup.answered)
        assertFalse(warmup.reviewing)
        // The stepper shows the five phases; none of them is open yet.
        assertEquals(LessonViewModel.STEPPER, lesson.state.value.phases.map { it.phase })
        assertEquals(emptyList<Phase>(), lesson.enabled())
        lesson.selectPhase(Phase.WATCH)
        assertEquals(Phase.WARMUP, lesson.state.value.shown)
    }

    @Test
    fun aLessonWithoutAWarmupStartsAtWatch() {
        val lesson = open(day24)
        assertEquals(Phase.WATCH, lesson.state.value.shown)
        assertNull(lesson.state.value.warmup)
        assertEquals("WATCH", row(day24).currentPhase)
    }

    /** Acceptance 3: answered correctly. With M18 the answer stays, marked, until Next. */
    @Test
    fun aRightWarmupAnswerIsMarkedAndNextGoesToWatch() {
        val lesson = openFresh()
        lesson.submitWarmup(warmupAnswer)
        assertEquals(Phase.WARMUP, lesson.state.value.shown)
        assertEquals(warmupAnswer, lesson.warmup().solved)
        assertNull(lesson.state.value.feedback)
        // Already stored.
        assertTrue(store.warmups.rows.getValue(day27).correct)
        // Nothing else can be answered.
        lesson.submitWarmup(warmupItem.wrong.first().answer)
        assertEquals(1, store.attempts.rows.value.size)
        lesson.nextAfterWarmup()
        assertEquals(Phase.WATCH, lesson.state.value.shown)
        assertNull(lesson.state.value.warmup)
        assertNull(lesson.state.value.feedback)
        assertNotNull(lesson.watch().run)
        assertEquals(listOf(Phase.WATCH), lesson.enabled())
        assertEquals("WATCH", row(day27).currentPhase)
        val stored = store.warmups.rows.getValue(day27)
        assertEquals(listOf(warmupRef.lesson, warmupRef.item, true), listOf(stored.sourceLessonId, stored.itemId, stored.correct))
        val attempt = store.attempts.rows.value.single()
        assertEquals(listOf("WARMUP", warmupRef.item, true), listOf(attempt.phase, attempt.itemId, attempt.correct))
        // It is not asked again.
        assertEquals(Phase.WATCH, open(day27).state.value.shown)
    }

    /** M18 (a): leaving after a right warm-up answer, before Next, loses nothing. */
    @Test
    fun aRightWarmupAnswerIsKeptWhenTheLessonIsLeftBeforeNext() {
        val first = openFresh()
        first.submitWarmup(warmupAnswer)
        val again = open(day27)
        assertEquals(Phase.WATCH, again.state.value.shown)
        assertEquals("WATCH", row(day27).currentPhase)
        assertTrue(store.warmups.rows.getValue(day27).correct)
    }

    /** M18 (a): a wrong warm-up answer is as before, with nothing marked. */
    @Test
    fun aWrongWarmupAnswerMarksNothing() {
        val lesson = openFresh()
        lesson.submitWarmup(warmupItem.wrong.first().answer)
        assertNull(lesson.warmup().solved)
        lesson.nextAfterWarmup()
        assertEquals(Phase.WARMUP, lesson.state.value.shown)
    }

    /** Acceptance 3: answered wrongly. */
    @Test
    fun aWrongWarmupAnswerIsExplainedThenTheEarlierSegmentPlaysThenWatchBegins() {
        val lesson = openFresh()
        val wrong = warmupItem.wrong.first()
        lesson.submitWarmup(wrong.answer)
        // The explanation and the replay, as in Predict, but with no second try.
        val feedback = lesson.state.value.feedback!!
        assertEquals(wrong.why, feedback.why)
        assertTrue(feedback.canReplay)
        assertFalse(feedback.retry)
        assertTrue(lesson.warmup().answered)
        assertFalse(lesson.warmup().reviewing)
        assertFalse(store.warmups.rows.getValue(day27).correct)
        lesson.submitWarmup(warmupAnswer)
        assertFalse("one answer only", store.warmups.rows.getValue(day27).correct)
        assertEquals(1, store.attempts.rows.value.size)

        lesson.openReplay()
        val replay = lesson.state.value.replay!!
        assertEquals(wrong.why, replay.why)
        assertFalse(replay.hideSource)
        assertTrue(replay.player.tokens.isNotEmpty())
        assertFalse(lesson.warmup().reviewing)

        // Closing the replay brings the segment of Day 24 that the question's `review` names.
        lesson.closeReplay()
        val review = lesson.warmup()
        assertTrue(review.reviewing)
        val segment = lessonFile(warmupRef.lesson).watch.single { it.id == warmupItem.review }
        assertEquals(segment.title, review.reviewTitle)
        assertEquals(segment.id, review.review!!.segmentId)
        assertEquals(segment.viz, review.review!!.viz)
        assertFalse(review.reviewEnded)
        // Not before the segment has been stepped to its end.
        lesson.finishWarmup()
        assertEquals(Phase.WARMUP, lesson.state.value.shown)
        assertEquals("WARMUP", row(day27).currentPhase)

        review.review!!.player.last()
        lesson.onWarmupReviewEnd()
        assertTrue(lesson.warmup().reviewEnded)
        lesson.finishWarmup()
        assertEquals(Phase.WATCH, lesson.state.value.shown)
        assertEquals("WATCH", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH), lesson.enabled())
        // Day 27's own first segment, and nothing of Day 24 was stored as watched here.
        assertEquals(lessonFile(day27).watch.first().id, lesson.watch().run!!.segmentId)
        assertEquals("", row(day27).watchedSegments)
    }

    @Test
    fun closingTheExplanationWithoutTheReplayAlsoBringsTheReview() {
        val lesson = openFresh()
        lesson.submitWarmup(warmupItem.wrong.first().answer)
        lesson.dismissFeedback()
        assertNull(lesson.state.value.feedback)
        assertTrue(lesson.warmup().reviewing)
        assertNotNull(lesson.warmup().review)
    }

    @Test
    fun aWarmupAnsweredWronglyIsNotAskedAgainWhenTheLessonIsReopened() {
        val first = openFresh()
        first.submitWarmup(warmupItem.wrong.first().answer)
        // The learner leaves with the explanation still open.
        val again = open(day27)
        assertEquals(Phase.WARMUP, again.state.value.shown)
        assertTrue(again.warmup().answered)
        assertTrue(again.warmup().reviewing)
        assertNull(again.warmup().code)
        again.submitWarmup(warmupAnswer)
        assertFalse(store.warmups.rows.getValue(day27).correct)
        again.warmup().review!!.player.last()
        again.onWarmupReviewEnd()
        again.finishWarmup()
        assertEquals(Phase.WATCH, again.state.value.shown)
    }
}
