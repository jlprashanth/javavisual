package com.javavisual.app.ui.lesson

import com.javavisual.app.ProgressStore
import com.javavisual.app.assetLessons
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.testScope
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.Phase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gating inside a lesson, and the Watch phase, on the real Day 24 and Day 27. */
class LessonViewModelTest {
    private val day24 = "java-s02-l12"
    private val day27 = "java-s02-l15"
    private val store = ProgressStore()
    private val registry = buildRegistry()

    private fun open(lessonId: String = day24, unlockAll: Boolean = false) = LessonViewModel(
        lessonId, assetLessons(), store.repository(unlockAll), Programs(registry), registry, Dispatchers.Unconfined, testScope(),
    )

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
