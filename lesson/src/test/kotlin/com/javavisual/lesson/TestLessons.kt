package com.javavisual.lesson

import com.javavisual.interp.java.JavaRuntime
import com.javavisual.lesson.engine.GenericFeedback
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.Trace
import java.io.File

/**
 * The real lesson files and the real interpreter, for every test of this module. The assets
 * are the test data; no lesson is retyped into a test.
 */
internal object TestLessons {
    val assetsDir = File(System.getProperty("javavisual.assetsDir") ?: error("javavisual.assetsDir is not set; run the tests with Gradle"))

    val registry = RuntimeRegistry(listOf(JavaRuntime()))
    val programs = Programs(registry)

    val courseText: String = File(assetsDir, "lessons/java/course.json").readText()

    /**
     * The course of the two development lessons, Day 24 and Day 27. They stay on disk (the engine
     * tests and the example of LESSON_FORMAT section 13 are written on them) but `course.json` no
     * longer lists them, so the tests that need them as a course use this one.
     */
    val devCourseText: String = """
        {
          "schema": 1, "language": "java", "title": "Java",
          "stages": [ { "id": "s02", "number": 2, "title": "Loops", "lessons": ["java-s02-l12", "java-s02-l15"] } ]
        }
    """.trimIndent()
    val genericText: String = File(assetsDir, "feedback/generic_java.json").readText()
    val generic: GenericFeedback = LessonJson.parseGenericFeedback(genericText)
    val grader = Grader(programs, generic)

    /** The text of a lesson file, found by its id as the app finds it. Null when there is no such file. */
    fun lessonText(id: String): String? {
        val parts = id.split('-')
        if (parts.size != 3) return null
        return File(assetsDir, "lessons/${parts[0]}/${parts[1]}/$id.json").takeIf { it.isFile }?.readText()
    }

    fun lesson(id: String): Lesson = LessonJson.parseLesson(lessonText(id) ?: error("no lesson file for $id"))

    /** Day 27, the complete example of LESSON_FORMAT section 13. */
    val example: Lesson by lazy { lesson(EXAMPLE_ID) }

    /** Day 24. */
    val day24: Lesson by lazy { lesson(DAY24_ID) }

    const val EXAMPLE_ID = "java-s02-l15"
    const val DAY24_ID = "java-s02-l12"

    fun trace(program: Program): Trace = when (val ran = programs.run(LanguageId.JAVA, program)) {
        is RunResult.Ran -> ran.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${ran.diagnostics}")
    }

    /** Runs the inside of `main`. The first line of [code] is line 3. */
    fun body(vararg code: String): Trace = trace(Program(ProgramFrame.BODY, code.toList()))
}
