package com.javavisual.app.ui.lesson

import com.javavisual.app.ProgressStore
import com.javavisual.app.assetLessons
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.testScope
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Phase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gating inside a lesson, and the Watch, Predict and Trace phases, on the real Day 24 and Day 27. */
class LessonViewModelTest {
    private val day24 = "java-s02-l12"
    private val day27 = "java-s02-l15"
    private val store = ProgressStore()
    private val registry = buildRegistry()
    private val programs = Programs(registry)
    private val lessons = assetLessons()

    private fun open(lessonId: String = day24, unlockAll: Boolean = false) = LessonViewModel(
        lessonId, lessons, store.repository(unlockAll), programs, registry, Dispatchers.Unconfined,
        { language -> Grader(programs, lessons.genericFeedback(language)) }, testScope(), store.clock,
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
        assertFalse(lesson.predict().solved)

        val attempt = store.attempts.rows.value.single()
        assertEquals(listOf("PREDICT", "p1", "1\n12\n123", false, "p1.wrong1"), listOf(attempt.phase, attempt.itemId, attempt.answer, attempt.correct, attempt.misconceptionId))
        assertEquals(at, attempt.replayStep)
        val item = store.items.rows.value.single()
        assertEquals(1 to false, item.attempts to item.done)
    }

    /** Acceptance 2. */
    @Test
    fun theRightAnswerMarksTheItemDoneAndBringsTheNextOne() {
        val lesson = openOn(Phase.PREDICT)
        lesson.submitPredict("1\n22\n333")
        assertNull(lesson.state.value.feedback)
        assertEquals(1, lesson.predict().page)
        assertEquals("p2", lesson.predict().itemId)
        assertEquals(InputKind.TEXT, lesson.predict().input)
        assertTrue(lesson.predict().solved)
        assertTrue(store.items.rows.value.single { it.itemId == "p1" }.done)
        assertTrue(store.attempts.rows.value.single().correct)

        // An answer the lesson did not foresee still gets a replay, without a reason.
        lesson.submitPredict("7")
        val feedback = lesson.state.value.feedback!!
        assertEquals("That is not how many times it runs.", feedback.headline)
        assertNull(feedback.why)
        assertTrue(feedback.canReplay)
        assertFalse(lesson.predict().solved)
        lesson.dismissFeedback()
        assertNull(lesson.state.value.feedback)

        lesson.submitPredict(" 10 ")
        assertEquals("p3", lesson.predict().itemId)
        assertEquals(InputKind.GRID, lesson.predict().input)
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
        lesson.previousPage()
        assertEquals("p1", lesson.predict().itemId)
        assertTrue(lesson.predict().canGoNext)
        assertFalse(lesson.predict().solved)
        lesson.nextPage()
        lesson.submitPredict("10")
        assertEquals("PREDICT", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT), lesson.enabled())

        lesson.submitPredict("\n*\n**\n***")
        assertEquals("TRACE", row(day27).currentPhase)
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT), lesson.complete())
        assertEquals(listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE), lesson.enabled())
        // The learner is on the closing page, not moved into Trace.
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
        assertFalse(again.predict().solved)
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
        // Trace shows as complete because its table is done; the phase stored is still Watch.
        assertEquals(listOf(Phase.TRACE), lesson.complete())
        assertEquals("WATCH", row(day27).currentPhase)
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
        // The warm-up is built in M10; until then the lesson starts at Watch.
        assertEquals(Phase.WATCH, lesson.state.value.shown)
        assertEquals(listOf(Phase.WATCH), lesson.enabled())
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
        assertTrue(lesson.watch().canGoNext)
        lesson.nextPage()
        assertEquals(1, lesson.watch().page)
        lesson.selectPhase(Phase.WRITE)
        assertEquals(Phase.WRITE, lesson.state.value.shown)
        // Looking is not doing: nothing was watched, and the phase stored is still Watch.
        assertEquals("", row(day27).watchedSegments)
        assertEquals("WATCH", row(day27).currentPhase)
    }
}
