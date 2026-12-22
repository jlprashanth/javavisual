package com.javavisual.lesson

import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.validate.LessonValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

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
        assertTrue("the lessons have programs to check", result.programs.distinctBy { it.source }.size >= 20)
        val failures = JdkComparison.failures(result.programs)
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} programs differ from the JDK:\n"))
    }

    @Test
    fun theCourseListsStagesOneToSixUpToDay96InOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        assertEquals(listOf("s01", "s02", "s03", "s04", "s05", "s06", "s07", "s08", "s09", "s10", "s11"), course.stages.map { it.id })
        assertEquals(
            (1..12).map { "java-s01-l%02d".format(it) } + (1..20).map { "java-s02-l%02d".format(it) } + (1..18).map { "java-s03-l%02d".format(it) } +
                (1..12).map { "java-s04-l%02d".format(it) } + (1..20).map { "java-s05-l%02d".format(it) } + (1..14).map { "java-s06-l%02d".format(it) } + (1..10).map { "java-s07-l%02d".format(it) } + (1..14).map { "java-s08-l%02d".format(it) } + (1..12).map { "java-s09-l%02d".format(it) } + (1..6).map { "java-s10-l%02d".format(it) } + (1..10).map { "java-s11-l%02d".format(it) },
            course.lessonIds,
        )
        assertEquals((1..148).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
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
