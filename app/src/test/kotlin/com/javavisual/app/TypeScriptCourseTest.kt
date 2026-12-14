package com.javavisual.app

import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.data.repo.SettingsRepository
import com.javavisual.app.lang.buildRegistry
import com.javavisual.app.ui.learn.LearnViewModel
import com.javavisual.app.ui.lesson.LessonViewModel
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.model.Phase
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TS3: the app offers the TypeScript course next to the Java one. The switcher's state, the two courses' progress
 * kept apart, and the lesson T1 through the lesson screen's own logic (watch, predict, trace, fix, write).
 */
class TypeScriptCourseTest {
    private val day24 = "java-s02-l12"
    private val t1 = "typescript-s01-l01"
    private val store = ProgressStore()
    private val settingsDao = FakeSettingDao()
    private val settings = SettingsRepository(settingsDao)
    private val registry = buildRegistry()
    private val programs = Programs(registry)
    private val both = listOf(LanguageId.JAVA, LanguageId.TYPESCRIPT)

    /** The real course files, TypeScript's as they are and Java's as the other tests use them. */
    private val lessons = assetLessons()

    private fun learn() = LearnViewModel(lessons, store.repository(), settings, both, scope = testScope())

    private fun lesson(unlockAll: Boolean = false) = LessonViewModel(
        t1, lessons, store.repository(unlockAll), programs, registry, Dispatchers.Unconfined,
        { language -> Grader(programs, lessons.genericFeedback(language)) }, testScope(), testScope(), store.clock,
    )

    private fun lessonFile() = runBlocking { lessons.lesson(t1) }

    private fun row(id: String): LessonProgressEntity = store.lessons.rows.value.getValue(id)

    @Test
    fun bothLanguagesHaveARuntimeAndTheSwitcherListsThem() {
        assertTrue(registry.has(LanguageId.JAVA))
        assertTrue(registry.has(LanguageId.TYPESCRIPT))
        assertEquals(both, learn().state.value.languages)
    }

    @Test
    fun theLearnScreenStartsOnJavaAndSwitchesToTheTypeScriptCourse() {
        val learn = learn()
        assertEquals(LanguageId.JAVA, learn.state.value.language)
        assertEquals("s02", learn.state.value.stages.single().id)

        learn.chooseLanguage(LanguageId.TYPESCRIPT)
        val state = learn.state.value
        assertEquals(LanguageId.TYPESCRIPT, state.language)
        val stage = state.stages.single()
        assertEquals("What differs from Java", stage.title)
        assertEquals(1, stage.number)
        assertEquals((1..16).map { "typescript-s01-l%02d".format(it) }, stage.lessons.map { it.id })
        val row = stage.lessons.first()
        assertEquals(t1, row.id)
        assertEquals(1, row.day)
        assertEquals("let, const and var", row.title)
        assertEquals(LessonState.AVAILABLE, row.state)
        assertEquals(row, state.continueLesson)

        learn.chooseLanguage(LanguageId.JAVA)
        assertEquals(LanguageId.JAVA, learn.state.value.language)
        assertEquals("s02", learn.state.value.stages.single().id)
    }

    @Test
    fun theChoiceIsKeptAndAnUnknownLanguageIsIgnored() {
        learn().chooseLanguage(LanguageId.TYPESCRIPT)
        assertEquals(LanguageId.TYPESCRIPT, runBlocking { settings.lastLanguage.first() })
        // Opened again, the Learn screen is on the language last chosen.
        assertEquals(LanguageId.TYPESCRIPT, learn().state.value.language)
        learn().chooseLanguage(LanguageId("cobol"))
        assertEquals(LanguageId.TYPESCRIPT, learn().state.value.language)
        // A learner whose build has only Java never sees a TypeScript course.
        val javaOnly = LearnViewModel(lessons, store.repository(), settings, listOf(LanguageId.JAVA), scope = testScope())
        assertEquals(LanguageId.JAVA, javaOnly.state.value.language)
    }

    /** Java progress is untouched by anything done in the TypeScript course, and the other way round. */
    @Test
    fun theTwoCoursesKeepTheirProgressApart() = runBlocking {
        val progress = store.repository()
        progress.start(day24, Phase.WATCH)
        progress.markPassed(day24)
        val javaRows = store.lessons.rows.value.filterKeys { it == day24 }

        val learn = learn()
        learn.chooseLanguage(LanguageId.TYPESCRIPT)
        fun first() = learn.state.value.stages.single().lessons.first()
        assertEquals(LessonState.AVAILABLE, first().state)
        progress.start(t1, Phase.WATCH)
        assertEquals(LessonState.IN_PROGRESS, first().state)
        progress.markPassed(t1)
        assertEquals(LessonState.PASSED, first().state)
        // The next lesson of the course is the one to continue with.
        assertEquals("typescript-s01-l02", learn.state.value.continueLesson?.id)

        assertEquals(javaRows, store.lessons.rows.value.filterKeys { it == day24 })
        learn.chooseLanguage(LanguageId.JAVA)
        assertEquals(LessonState.PASSED, learn.state.value.stages.flatMap { it.lessons }.first { it.id == day24 }.state)
    }

    @Test
    fun theFirstTypeScriptLessonOpensInANormalBuildWithoutAWarmUp() {
        val lesson = lesson()
        val state = lesson.state.value
        assertTrue(state.loaded)
        assertFalse(state.locked)
        assertNull(state.warmup)
        assertEquals(Phase.WATCH, state.shown)
        // The code shown is the assembled TypeScript program, coloured by the TypeScript tokenizer.
        val watch = state.watch!!.run!!
        assertEquals("12\n", watch.player.trace.stdout)
        assertTrue(watch.player.tokens.isNotEmpty())
    }

    @Test
    fun aWrongPredictChoiceIsExplainedAndReplayedAtItsStepInTypeScript() {
        val lesson = lesson(unlockAll = true).also { it.selectPhase(Phase.PREDICT) }
        // p1 asks the value of i after a var loop; the learner who says 2 is shown why.
        lesson.submitPredict("2")
        val feedback = lesson.state.value.feedback!!
        assertEquals(lessonFile().predict[0].wrong[0].why, feedback.why)
        assertTrue(feedback.canReplay)
        lesson.openReplay()
        assertNotNull(lesson.state.value.replay)
    }

    @Test
    fun theWritePhasePassesOnlyThroughItsTestsAndAWrongFormIsExplained() {
        val file = lessonFile()
        val lesson = lesson(unlockAll = true).also { it.selectPhase(Phase.WRITE) }
        // The mistake the lesson is about: a new variable instead of changing sum.
        lesson.runCode(file.write.solution.joinToString("\n").replace("sum = sum + odd;", "const next = sum + odd;"))
        val failed = lesson.state.value.code!!.result!!
        assertFalse(failed.passed)
        assertEquals(file.write.mutants.single { it.id == "new-variable" }.why, failed.why)
        assertEquals(LessonProgressEntity.IN_PROGRESS, row(t1).state)
        lesson.closeResult()

        lesson.runCode(file.write.solution.joinToString("\n"))
        assertTrue(lesson.state.value.code?.result?.passed ?: true)
        assertEquals(LessonProgressEntity.PASSED, row(t1).state)
        assertEquals(Phase.DONE, lesson.state.value.shown)
        assertEquals("typescript-s01-l02", lesson.state.value.done!!.next?.id)
    }

    @Test
    fun theFixPhaseShowsTheBugAndAcceptsTheRepair() {
        val file = lessonFile()
        val lesson = lesson(unlockAll = true).also { it.selectPhase(Phase.FIX) }
        lesson.runCode(file.fix.code.joinToString("\n"))
        assertFalse(lesson.state.value.code!!.result!!.passed)
        lesson.closeResult()
        lesson.runCode(file.fix.fixed.joinToString("\n"))
        val result = lesson.state.value.code!!.result!!
        assertTrue(result.passed)
        assertEquals(file.fix.bugWhy, result.bugWhy)
    }
}
