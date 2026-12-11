package com.javavisual.lesson

import com.javavisual.interp.java.DifferentialRunner
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.validate.LessonValidator
import com.javavisual.trace.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * The content gate: `course.json` and every lesson file it lists, as they are in
 * `app/src/main/assets`, must pass every validator rule, and every program in them must
 * print under the real JDK what it prints here. A lesson that breaks a rule fails the build.
 */
class LessonAssetsTest {
    private val result = LessonValidator(TestLessons.programs).validate(TestLessons.courseText, TestLessons::lessonText, TestLessons.genericText)

    @Test
    fun everyLessonPassesEveryValidatorRule() {
        val problems = result.problems
        if (problems.isNotEmpty()) fail(problems.joinToString("\n", prefix = "${problems.size} problems in the lesson files:\n"))
    }

    /** Rule V13. */
    @Test
    fun everyProgramPrintsTheSameUnderTheRealJdk() {
        // The same program text is checked once, however many items use it.
        val programs = result.programs.distinctBy { it.source }
        assertTrue("the lessons have programs to check", programs.size >= 20)

        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors().coerceIn(1, 8))
        val failures = try {
            pool.invokeAll(programs.map { program -> Callable { compare(program) } }).mapNotNull { it.get() }
        } finally {
            pool.shutdown()
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} programs differ from the JDK:\n"))
    }

    /** Null when the JDK agrees; otherwise what differs. */
    private fun compare(program: LessonValidator.CheckedProgram): String? {
        val jdk = try {
            DifferentialRunner.run(program.source)
        } catch (e: IllegalStateException) {
            return "V13 ${program.where}: ${e.message}"
        }
        val trace = program.trace
        val outcome = trace.outcome
        val thrown = (outcome as? Outcome.Uncaught)?.typeName
        if (!DifferentialRunner.sameOutput(jdk, trace.stdout, thrown)) {
            return "V13 ${program.where}: the JDK prints ${quoted(jdk.stdout)}, here it prints ${quoted(trace.stdout)}"
        }
        if (jdk.exceptionType != thrown) return "V13 ${program.where}: the JDK ends with ${jdk.exceptionType ?: "a normal end"}, here it ends with ${thrown ?: "a normal end"}"
        // The JDK's wording for these two depends on how the program was compiled; a stack overflow has no message
        // in the JDK, and how deep it went is not compared (see DifferentialRunner.bothOverflowed).
        val messageMatters = thrown != null && thrown != "NullPointerException" && thrown != "ClassCastException" &&
            thrown != DifferentialRunner.STACK_OVERFLOW
        if (messageMatters && jdk.exceptionMessage != (outcome as Outcome.Uncaught).message) {
            return "V13 ${program.where}: the JDK's message is ${jdk.exceptionMessage}, here it is ${outcome.message}"
        }
        return null
    }

    private fun quoted(text: String) = "\"" + text.replace("\n", "\\n") + "\""

    @Test
    fun theCourseListsStagesOneToFourUpToDay62InOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        assertEquals(listOf("s01", "s02", "s03", "s04"), course.stages.map { it.id })
        assertEquals(
            (1..12).map { "java-s01-l%02d".format(it) } + (1..20).map { "java-s02-l%02d".format(it) } + (1..18).map { "java-s03-l%02d".format(it) } +
                (1..12).map { "java-s04-l%02d".format(it) },
            course.lessonIds,
        )
        assertEquals((1..62).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    /** LESSON_FORMAT section 4: no two lessons of the course share a warm-up item. */
    @Test
    fun noTwoLessonsOfTheCourseShareAWarmUpItem() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val items = course.lessonIds.mapNotNull { id -> TestLessons.lesson(id).warmup?.let { it.lesson to it.item } }
        assertEquals(items.distinct(), items)
    }

    @Test
    fun theFixtureCourseOfDay24AndDay27PassesTheValidator() {
        val course = LessonJson.parseCourse(TestLessons.devCourseText)
        assertEquals(listOf(24, 27), course.lessonIds.map { TestLessons.lesson(it).day })
        val problems = LessonValidator(TestLessons.programs).validate(TestLessons.devCourseText, TestLessons::devLessonText, TestLessons.genericText).problems
        assertEquals(emptyList<LessonValidator.Problem>(), problems)
    }

    @Test
    fun theExampleLessonIsTheOneOfTheDocument() {
        // LESSON_FORMAT section 13 holds the file; the asset must be that text, character for character.
        val document = TestLessons.assetsDir.resolve("../../../../docs/LESSON_FORMAT.md").normalize()
        assertTrue("found $document", document.isFile)
        val text = document.readText().replace("\r\n", "\n")
        val start = text.indexOf("```json\n{\n  \"schema\": 1,\n  \"id\": \"java-s02-l15\"")
        assertTrue("the document holds the example", start >= 0)
        val from = start + "```json\n".length
        val example = text.substring(from, text.indexOf("\n```", from) + 1)
        assertEquals(example, TestLessons.lessonText(TestLessons.EXAMPLE_ID)!!.replace("\r\n", "\n"))
    }
}
