package com.javavisual.app.data.repo

import com.javavisual.app.FakeLabSnippetDao
import com.javavisual.app.FakeSettingDao
import com.javavisual.app.ProgressStore
import com.javavisual.app.data.db.AttemptEntity
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.labRepository
import com.javavisual.lesson.model.Phase
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Progress, gating, snippets and settings on in-memory tables. */
class ProgressRepositoryTest {
    private val ids = listOf("a", "b", "c")

    private fun row(id: String, passed: Boolean = false) = LessonProgressEntity(
        lessonId = id,
        state = if (passed) LessonProgressEntity.PASSED else LessonProgressEntity.IN_PROGRESS,
        currentPhase = if (passed) "DONE" else "WATCH",
        watchedSegments = "",
        failedWriteRuns = 0,
        startedAt = 1,
        passedAt = if (passed) 2 else null,
    )

    private fun states(rows: List<LessonProgressEntity>, unlockAll: Boolean = false) =
        ProgressRepository.lessonStates(ids, rows, unlockAll).values.toList()

    // ---- Lock states ----

    @Test
    fun onlyTheFirstLessonIsOpenAtTheStart() {
        assertEquals(listOf(LessonState.AVAILABLE, LessonState.LOCKED, LessonState.LOCKED), states(emptyList()))
    }

    @Test
    fun aStartedLessonDoesNotOpenTheNext() {
        assertEquals(listOf(LessonState.IN_PROGRESS, LessonState.LOCKED, LessonState.LOCKED), states(listOf(row("a"))))
    }

    @Test
    fun passingALessonOpensExactlyTheNextOne() {
        assertEquals(listOf(LessonState.PASSED, LessonState.AVAILABLE, LessonState.LOCKED), states(listOf(row("a", passed = true))))
        assertEquals(
            listOf(LessonState.PASSED, LessonState.PASSED, LessonState.IN_PROGRESS),
            states(listOf(row("a", passed = true), row("b", passed = true), row("c"))),
        )
    }

    @Test
    fun aVerificationBuildLocksNothingAndStoresNothing() {
        assertEquals(listOf(LessonState.AVAILABLE, LessonState.AVAILABLE, LessonState.AVAILABLE), states(emptyList(), unlockAll = true))
        assertEquals(listOf(LessonState.AVAILABLE, LessonState.IN_PROGRESS, LessonState.AVAILABLE), states(listOf(row("b")), unlockAll = true))
    }

    /** Acceptance 5: a lesson started in a verification build is locked again in a normal build, and its row is kept. */
    @Test
    fun aLessonStartedOutOfOrderIsLockedAgainInANormalBuild() {
        assertEquals(listOf(LessonState.AVAILABLE, LessonState.LOCKED, LessonState.LOCKED), states(listOf(row("b"))))
        // Even a passed one: the lesson before it is not passed.
        assertEquals(listOf(LessonState.AVAILABLE, LessonState.LOCKED, LessonState.AVAILABLE), states(listOf(row("b", passed = true))))
    }

    // ---- Stored progress ----

    @Test
    fun startMakesTheRowOnceAndKeepsWhatIsThere() = runBlocking {
        val store = ProgressStore()
        val progress = store.repository()
        assertNull(progress.progress("a").first())
        progress.start("a", Phase.WATCH)
        progress.markSegmentWatched("a", "w1")
        progress.start("a", Phase.WATCH)
        val row = progress.progress("a").first()!!
        assertEquals(LessonProgressEntity.IN_PROGRESS, row.state)
        assertEquals("WATCH", row.currentPhase)
        assertEquals("w1", row.watchedSegments)
    }

    @Test
    fun watchedSegmentsAreKeptInOrderAndOnce() = runBlocking {
        val progress = ProgressStore().repository()
        progress.start("a", Phase.WATCH)
        progress.markSegmentWatched("a", "w1")
        progress.markSegmentWatched("a", "w2")
        progress.markSegmentWatched("a", "w1")
        val row = progress.progress("a").first()
        assertEquals("w1,w2", row!!.watchedSegments)
        assertEquals(listOf("w1", "w2"), ProgressRepository.watchedSegments(row))
        assertEquals(emptyList<String>(), ProgressRepository.watchedSegments(null))
    }

    @Test
    fun nothingIsWrittenForALessonThatWasNotStarted() = runBlocking {
        val store = ProgressStore()
        val progress = store.repository()
        progress.setPhase("a", Phase.PREDICT)
        progress.markSegmentWatched("a", "w1")
        progress.markPassed("a")
        assertEquals(0, progress.addFailedWriteRun("a"))
        assertEquals(emptyMap<String, LessonProgressEntity>(), store.lessons.rows.value)
    }

    @Test
    fun phaseFailedRunsAndPassing() = runBlocking {
        val progress = ProgressStore().repository()
        progress.start("a", Phase.WATCH)
        progress.setPhase("a", Phase.WRITE)
        assertEquals(1, progress.addFailedWriteRun("a"))
        assertEquals(2, progress.addFailedWriteRun("a"))
        progress.markPassed("a")
        val row = progress.progress("a").first()!!
        assertEquals(LessonProgressEntity.PASSED, row.state)
        assertEquals("DONE", row.currentPhase)
        assertEquals(2, row.failedWriteRuns)
        assertNotNull(row.passedAt)
        // Passing again does not move the time.
        progress.markPassed("a")
        assertEquals(row.passedAt, progress.progress("a").first()!!.passedAt)
    }

    @Test
    fun attemptsItemsAndDrafts() = runBlocking {
        val store = ProgressStore()
        val progress = store.repository()
        fun attempt(phase: String, item: String) = AttemptEntity(
            lessonId = "a", phase = phase, itemId = item, at = 1, answer = "x", correct = false, misconceptionId = null, replayStep = 3,
        )
        progress.recordAttempt(attempt("PREDICT", "p1"))
        progress.recordAttempt(attempt("PREDICT", "p1"))
        progress.recordAttempt(attempt("WRITE", "write"))
        progress.markItemDone("a", Phase.PREDICT, "p1")
        assertEquals(3, store.attempts.rows.value.size)
        val item = store.items.rows.value.single()
        assertEquals(2, item.attempts)
        assertEquals(true, item.done)

        assertNull(progress.draft("a", Phase.WRITE).first())
        progress.saveDraft("a", Phase.WRITE, "int x;")
        progress.saveDraft("a", Phase.WRITE, "int y;")
        assertEquals("int y;", progress.draft("a", Phase.WRITE).first())
        assertNull(progress.draft("a", Phase.FIX).first())
    }

    // ---- Lab snippets ----

    @Test
    fun aSnippetIsNamedByItsIdAndTheOneChangedLastComesFirst() = runBlocking {
        val dao = FakeLabSnippetDao()
        val lab = labRepository(dao)
        val first = lab.save(null, LanguageId.JAVA, "one") { "Snippet $it" }
        val second = lab.save(null, LanguageId.JAVA, "two") { "Snippet $it" }
        assertEquals(listOf("Snippet 2", "Snippet 1"), lab.list(LanguageId.JAVA).first().map { it.title })
        assertEquals(second, lab.newest()!!.id)

        assertEquals(first, lab.save(first, LanguageId.JAVA, "one, changed") { error("an old snippet keeps its name") })
        assertEquals("one, changed", lab.load(first)!!.code)
        assertEquals(first, lab.newest()!!.id)
        assertEquals(emptyList<Any>(), lab.list(LanguageId.TYPESCRIPT).first())

        lab.delete(first)
        assertNull(lab.load(first))
        // Saving under an id that is gone makes a new snippet instead of losing the text.
        val again = lab.save(first, LanguageId.JAVA, "kept") { "Snippet $it" }
        assertEquals("kept", lab.load(again)!!.code)
    }

    // ---- Settings ----

    @Test
    fun settingsReadTheirDefaultsAndWhatWasStored() = runBlocking {
        val dao = FakeSettingDao()
        val settings = SettingsRepository(dao)
        assertEquals(ThemeSetting.SYSTEM, settings.theme.first())
        assertEquals(14, settings.editorFontSp.first())
        assertEquals(false, settings.dotsDefault.first())
        assertEquals(1f, settings.playSpeed.first())
        assertEquals(LanguageId.JAVA, settings.lastLanguage.first())

        settings.setTheme(ThemeSetting.DARK)
        settings.setEditorFontSp(16)
        settings.setDotsDefault(true)
        settings.setPlaySpeed(0.5f)
        assertEquals(mapOf("theme" to "dark", "editorFontSp" to "16", "dotsDefault" to "true", "playSpeed" to "0.5"), dao.rows.value)
        assertEquals(ThemeSetting.DARK, settings.theme.first())
        assertEquals(16, settings.editorFontSp.first())
        assertEquals(true, settings.dotsDefault.first())
        assertEquals(0.5f, settings.playSpeed.first())
        settings.setPlaySpeed(2f)
        assertEquals("2", dao.rows.value["playSpeed"])
        assertThrows(IllegalArgumentException::class.java) { runBlocking { settings.setPlaySpeed(3f) } }
        Unit
    }
}
