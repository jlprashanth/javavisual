package com.javavisual.app.data.repo

import com.javavisual.app.ui.learn.LearnViewModel
import com.javavisual.app.ui.learn.LessonRow
import com.javavisual.trace.LanguageId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The repository on the real asset files, read from the source tree as the app reads them from the APK. */
class LessonRepositoryTest {
    /** Gradle runs unit tests with the module directory as the working directory. */
    private val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
    private val read = ArrayList<String>()
    private val repository = LessonRepository({ path ->
        read.add(path)
        File(assets, path).readText()
    })

    @Test
    fun thePathOfALessonComesFromItsId() {
        assertEquals("lessons/java/s02/java-s02-l15.json", LessonRepository.lessonPath("java-s02-l15"))
        assertEquals("lessons/java/course.json", LessonRepository.coursePath(LanguageId.JAVA))
        assertEquals("feedback/generic_java.json", LessonRepository.feedbackPath(LanguageId.JAVA))
        assertThrows(IllegalArgumentException::class.java) { LessonRepository.lessonPath("lesson15") }
    }

    @Test
    fun theCourseItsLessonsAndTheGenericFeedbackAreRead() = runBlocking {
        val course = repository.course(LanguageId.JAVA)
        assertEquals(listOf("java-s02-l12", "java-s02-l15"), course.lessonIds)
        assertEquals("The inner limit can be the outer counter", repository.lesson("java-s02-l15").title)
        assertEquals(20, repository.genericFeedback(LanguageId.JAVA).rules.size)
    }

    @Test
    fun aFileIsReadOnce() = runBlocking {
        val first = repository.lesson("java-s02-l12")
        assertSame(first, repository.lesson("java-s02-l12"))
        assertSame(repository.course(LanguageId.JAVA), repository.course(LanguageId.JAVA))
        assertEquals(listOf("lessons/java/s02/java-s02-l12.json", "lessons/java/course.json"), read)
    }

    @Test
    fun theLearnTabListsTheLessonsByDayAndTitle() = runBlocking {
        val rows = LearnViewModel.rows(repository)
        assertEquals(
            listOf(
                LessonRow("java-s02-l12", 24, "A loop inside a loop"),
                LessonRow("java-s02-l15", 27, "The inner limit can be the outer counter"),
            ),
            rows,
        )
        assertTrue(rows.zipWithNext().all { (a, b) -> a.day < b.day })
    }
}
