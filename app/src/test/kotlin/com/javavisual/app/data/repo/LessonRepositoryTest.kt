package com.javavisual.app.data.repo

import com.javavisual.trace.LanguageId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import com.javavisual.app.assetText

/** The repository on the real asset files, read from the source tree as the app reads them from the APK. The course is the development course (see `assetText`). */
class LessonRepositoryTest {
    private val read = ArrayList<String>()
    private val repository = LessonRepository({ path ->
        read.add(path)
        assetText(path)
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
        assertEquals(26, repository.genericFeedback(LanguageId.JAVA).rules.size)
    }

    @Test
    fun theRealCourseListsStagesOneToSixUpToDay96() = runBlocking {
        val real = LessonRepository({ path -> assetText(path, realCourse = true) })
        val course = real.course(LanguageId.JAVA)
        assertEquals(
            (1..12).map { "java-s01-l%02d".format(it) } + (1..20).map { "java-s02-l%02d".format(it) } + (1..18).map { "java-s03-l%02d".format(it) } +
                (1..12).map { "java-s04-l%02d".format(it) } + (1..20).map { "java-s05-l%02d".format(it) } + (1..14).map { "java-s06-l%02d".format(it) } + (1..10).map { "java-s07-l%02d".format(it) } + (1..14).map { "java-s08-l%02d".format(it) } + (1..12).map { "java-s09-l%02d".format(it) } + (1..6).map { "java-s10-l%02d".format(it) } + (1..10).map { "java-s11-l%02d".format(it) },
            course.lessonIds,
        )
        assertEquals((1..148).toList(), course.lessonIds.map { real.lesson(it).day })
    }

    @Test
    fun theDevelopmentStageIsAddedToTheCourseOnlyWhenAskedFor() = runBlocking {
        val plain = LessonRepository({ path -> assetText(path, realCourse = true) })
        assertEquals(listOf("s01", "s02", "s03", "s04", "s05", "s06", "s07", "s08", "s09", "s10", "s11"), plain.course(LanguageId.JAVA).stages.map { it.id })
        val development = LessonRepository({ path -> assetText(path, realCourse = true) }, withDevelopment = true)
        val course = development.course(LanguageId.JAVA)
        // After the stages of the course, never before them, and not part of the course file.
        assertEquals(listOf("s01", "s02", "s03", "s04", "s05", "s06", "s07", "s08", "s09", "s10", "s11", "s00"), course.stages.map { it.id })
        assertEquals(listOf("java-s00-l01", "java-s00-l02"), course.stages.last().lessons)
        assertEquals("A method gives a value back", development.lesson("java-s00-l01").title)
        assertEquals("lessons/java/course-dev.json", LessonRepository.developmentCoursePath(LanguageId.JAVA))
        assertEquals("lessons/java/s00/java-s00-l01.json", LessonRepository.lessonPath("java-s00-l01"))
    }

    @Test
    fun aLanguageWithoutADevelopmentStageStillLoadsInAVerificationBuild() = runBlocking {
        // The check app (`-PunlockAll=true`) asks for the development stage of every language; TypeScript has none
        // (there is no lessons/typescript/course-dev.json), and the Learn screen used to crash when it was chosen.
        val development = LessonRepository({ path -> assetText(path, realCourse = true) }, withDevelopment = true)
        val plain = LessonRepository({ path -> assetText(path, realCourse = true) })
        val course = development.course(LanguageId.TYPESCRIPT)
        assertEquals(plain.course(LanguageId.TYPESCRIPT).stages.map { it.id }, course.stages.map { it.id })
        // A missing course.json is still a broken build, not an empty course.
        assertThrows(java.io.FileNotFoundException::class.java) {
            runBlocking { LessonRepository({ _ -> assetText("lessons/none/course.json") }, withDevelopment = true).course(LanguageId("none")) }
        }
        Unit
    }

    @Test
    fun aFileIsReadOnce() = runBlocking {
        val first = repository.lesson("java-s02-l12")
        assertSame(first, repository.lesson("java-s02-l12"))
        assertSame(repository.course(LanguageId.JAVA), repository.course(LanguageId.JAVA))
        assertEquals(listOf("lessons/java/s02/java-s02-l12.json", "lessons/java/course.json"), read)
    }
}
