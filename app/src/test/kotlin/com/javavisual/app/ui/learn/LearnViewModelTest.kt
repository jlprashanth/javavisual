package com.javavisual.app.ui.learn

import com.javavisual.app.ProgressStore
import com.javavisual.app.assetLessons
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.testScope
import com.javavisual.lesson.model.Phase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Learn screen's lock states on the real course (Day 24, then Day 27). */
class LearnViewModelTest {
    private val day24 = "java-s02-l12"
    private val day27 = "java-s02-l15"
    private val store = ProgressStore()

    private fun viewModel(unlockAll: Boolean = false) = LearnViewModel(assetLessons(), store.repository(unlockAll), scope = testScope())

    private fun LearnUiState.lesson(id: String) = stages.flatMap { it.lessons }.single { it.id == id }

    @Test
    fun aFreshInstallHasDay24OpenAndDay27Locked() {
        val state = viewModel().state.value
        assertTrue(state.loaded)
        val stage = state.stages.single()
        assertEquals("s02", stage.id)
        assertEquals(2, stage.number)
        assertEquals("Loops", stage.title)
        assertEquals(
            listOf(
                LessonRow(day24, 24, "A loop inside a loop", LessonState.AVAILABLE),
                LessonRow(day27, 27, "The inner limit can be the outer counter", LessonState.LOCKED),
            ),
            stage.lessons,
        )
        assertTrue(state.lesson(day24).opens)
        assertFalse(state.lesson(day27).opens)
        assertEquals(day24, state.continueLesson?.id)
        assertEquals("s02", state.continueStage)
    }

    @Test
    fun theListFollowsWhatIsStored() = runBlocking {
        val viewModel = viewModel()
        val progress = store.repository()
        progress.start(day24, Phase.WATCH)
        assertEquals(LessonState.IN_PROGRESS, viewModel.state.value.lesson(day24).state)
        assertEquals(LessonState.LOCKED, viewModel.state.value.lesson(day27).state)
        assertEquals(day24, viewModel.state.value.continueLesson?.id)

        progress.markPassed(day24)
        assertEquals(LessonState.PASSED, viewModel.state.value.lesson(day24).state)
        assertEquals(LessonState.AVAILABLE, viewModel.state.value.lesson(day27).state)
        assertEquals(day27, viewModel.state.value.continueLesson?.id)

        progress.start(day27, Phase.WATCH)
        progress.markPassed(day27)
        assertNull("nothing is left to continue", viewModel.state.value.continueLesson)
        assertEquals("s02", viewModel.state.value.continueStage)
    }

    /** Acceptance 5. */
    @Test
    fun aVerificationBuildOpensDay27AndANormalBuildLocksItAgainWithItsProgressKept() = runBlocking {
        val unlocked = viewModel(unlockAll = true)
        assertEquals(LessonState.AVAILABLE, unlocked.state.value.lesson(day27).state)
        store.repository(unlockAll = true).start(day27, Phase.WATCH)
        assertEquals(LessonState.IN_PROGRESS, unlocked.state.value.lesson(day27).state)

        val normal = viewModel()
        assertEquals(LessonState.LOCKED, normal.state.value.lesson(day27).state)
        assertEquals(day24, normal.state.value.continueLesson?.id)
        assertTrue("the row is kept", day27 in store.lessons.rows.value)
    }
}
