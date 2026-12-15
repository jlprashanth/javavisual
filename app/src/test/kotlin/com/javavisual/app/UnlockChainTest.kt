package com.javavisual.app

import com.javavisual.app.data.repo.LessonRepository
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
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The lock chain of a learner's build (`unlockAll` off) on the real courses: only the first lesson is open, and passing a
 * lesson opens the next one and nothing else. It is what a person would have to play through on a locked check app, lesson
 * after lesson; the two places where it is most likely to break, the first lesson of a stage after the last of the one before
 * (Day 82 then Day 83) and the first two lessons of the TypeScript course, are also played through the lesson screen itself.
 */
class UnlockChainTest {
    private val store = ProgressStore()
    private val settings = SettingsRepository(FakeSettingDao())
    private val registry = buildRegistry()
    private val programs = Programs(registry)
    private val both = listOf(LanguageId.JAVA, LanguageId.TYPESCRIPT)

    /** The real courses, `course.json` of Java included (`assetLessons` gives Java a two-lesson course of its own). */
    private val lessons = LessonRepository({ path -> assetText(path, realCourse = true) }, Dispatchers.Unconfined)

    /** The Learn screen of a learner's build: no lesson is open that the lock chain does not open. */
    private fun learn() = LearnViewModel(lessons, store.repository(), settings, both, scope = testScope())

    /** The lesson screen of [id], in a learner's build or (to reach the Write at once) a verification build. */
    private fun screen(id: String, unlockAll: Boolean = false) = LessonViewModel(
        id, lessons, store.repository(unlockAll), programs, registry, Dispatchers.Unconfined,
        { language -> Grader(programs, lessons.genericFeedback(language)) }, testScope(), testScope(), store.clock,
    )

    /** Passed as the Write phase leaves it: a row that was started, then marked passed. */
    private suspend fun pass(id: String) {
        val progress = store.repository()
        progress.start(id, Phase.WATCH)
        progress.markPassed(id)
    }

    private fun states(learn: LearnViewModel): Map<String, LessonState> = learn.state.value.stages.flatMap { it.lessons }.associate { it.id to it.state }

    @Test
    fun passingALessonOpensTheNextOneAndOnlyThatOneInBothCourses() = runBlocking {
        for (language in both) {
            val ids = lessons.course(language).lessonIds
            val learn = learn()
            learn.chooseLanguage(language)
            assertEquals(ids, learn.state.value.stages.flatMap { it.lessons }.map { it.id })

            for ((at, id) in ids.withIndex()) {
                val later = ids.drop(at + 1)
                // Before: this lesson is the one open lesson; every earlier one is passed, every later one is locked.
                val before = states(learn)
                assertEquals("$id before", LessonState.AVAILABLE, before.getValue(id))
                assertTrue("$id before: ${ids.take(at).filter { before[it] != LessonState.PASSED }} not passed", ids.take(at).all { before[it] == LessonState.PASSED })
                assertTrue("$id before: ${later.filter { before[it] != LessonState.LOCKED }} not locked", later.all { before[it] == LessonState.LOCKED })

                // Started is not passed: the next lesson stays locked.
                store.repository().start(id, Phase.WATCH)
                assertEquals(LessonState.IN_PROGRESS, states(learn).getValue(id))
                assertTrue("$id started", later.all { states(learn)[it] == LessonState.LOCKED })

                // Passed: the next one opens, the one after it does not.
                pass(id)
                val after = states(learn)
                assertEquals(LessonState.PASSED, after.getValue(id))
                later.firstOrNull()?.let { assertEquals("$id passed opens ${it}", LessonState.AVAILABLE, after.getValue(it)) }
                assertTrue("$id passed", later.drop(1).all { after[it] == LessonState.LOCKED })
                assertEquals(later.firstOrNull(), learn.state.value.continueLesson?.id)
            }
        }
    }

    /** Day 83 is the first lesson of Stage 6, after Day 82, the last of Stage 5: a stage boundary is no different from any other. */
    @Test
    fun passingDay82WithItsWriteOpensDay83() = runBlocking {
        val ids = lessons.course(LanguageId.JAVA).lessonIds
        val day82 = ids.single { lessons.lesson(it).day == 82 }
        val day83 = ids.single { lessons.lesson(it).day == 83 }
        assertEquals(ids.indexOf(day82) + 1, ids.indexOf(day83))
        assertTrue(day82 != day83 && day82.substringBeforeLast("-l") != day83.substringBeforeLast("-l"))
        ids.take(ids.indexOf(day82)).forEach { pass(it) }

        val learn = learn()
        assertEquals(LessonState.AVAILABLE, states(learn).getValue(day82))
        assertEquals(LessonState.LOCKED, states(learn).getValue(day83))
        assertTrue("Day 83 is locked before Day 82 is passed", screen(day83).state.value.locked)

        // Day 82 played to its end: the solution in the Write passes every test. (The verification build reaches the Write at once.)
        val write = screen(day82, unlockAll = true).also { it.selectPhase(Phase.WRITE) }
        val file = lessons.lesson(day82)
        write.runCode(file.write.solution.joinToString("\n"))
        assertTrue(write.state.value.code?.result?.passed ?: true)
        assertEquals(Phase.DONE, write.state.value.shown)
        assertEquals(day83, write.state.value.done!!.next?.id)

        assertEquals(LessonState.PASSED, states(learn).getValue(day82))
        assertEquals(LessonState.AVAILABLE, states(learn).getValue(day83))
        assertEquals(day83, learn.state.value.continueLesson?.id)
        assertFalse("Day 83 opens once Day 82 is passed", screen(day83).state.value.locked)
        // Only that one: Day 84 waits for Day 83.
        assertTrue(screen(ids[ids.indexOf(day83) + 1]).state.value.locked)
    }

    @Test
    fun passingTypeScriptLesson1WithItsWriteOpensLesson2() = runBlocking {
        val ids = lessons.course(LanguageId.TYPESCRIPT).lessonIds
        val (first, second, third) = ids
        val learn = learn()
        learn.chooseLanguage(LanguageId.TYPESCRIPT)
        assertEquals(LessonState.AVAILABLE, states(learn).getValue(first))
        assertTrue("lesson 2 is locked before lesson 1 is passed", screen(second).state.value.locked)
        assertFalse(screen(first).state.value.locked)

        val write = screen(first, unlockAll = true).also { it.selectPhase(Phase.WRITE) }
        write.runCode(lessons.lesson(first).write.solution.joinToString("\n"))
        assertEquals(Phase.DONE, write.state.value.shown)
        assertEquals(second, write.state.value.done!!.next?.id)

        assertEquals(LessonState.PASSED, states(learn).getValue(first))
        assertEquals(LessonState.AVAILABLE, states(learn).getValue(second))
        assertEquals(second, learn.state.value.continueLesson?.id)
        assertFalse("lesson 2 opens once lesson 1 is passed", screen(second).state.value.locked)
        assertTrue("lesson 3 still waits", screen(third).state.value.locked)
    }
}
