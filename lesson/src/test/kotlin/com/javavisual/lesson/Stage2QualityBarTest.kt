package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.Lesson
import com.javavisual.trace.WriteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * M18 part 2: the quality bar of LESSON_FORMAT section 12 for Days 13 to 32, where a test can
 * check it. Item 7 (the Write is new), item 12 (hint 2 works one example through, without code),
 * and the Writes that were replaced because an earlier phase already showed them.
 */
class Stage2QualityBarTest {
    private val stage2 = LessonJson.parseCourse(TestLessons.courseText).lessonIds
        .filter { it.startsWith("java-s02-") }
        .map { TestLessons.lesson(it) }

    private fun day(number: Int) = stage2.single { it.day == number }

    /**
     * Item 7. A Write is not new when a program shown earlier in the lesson solves it once its
     * fixed numbers are replaced by the Write's inputs (Day 23's Write was its Watch 2 with n).
     * Compared with every number and every input name blanked out.
     */
    @Test
    fun noWriteIsAProgramShownEarlierInItsLesson() {
        assertEquals(20, stage2.size)
        for (lesson in stage2) {
            val inputs = inputNames(lesson)
            val solution = lesson.write.solution.let { if (lesson.write.mode == WriteMode.FILE) it.drop(2).dropLast(2) else it }
            val target = blanked(solution, inputs)
            val earlier = lesson.watch.map { it.id to it.program.code } +
                lesson.predict.map { it.id to it.program.code } +
                lesson.trace.map { it.id to it.program.code } +
                listOf("fix code" to lesson.fix.code, "fix fixed" to lesson.fix.fixed)
            for ((id, code) in earlier) {
                assertTrue("Day ${lesson.day}: $id is the Write's program", blanked(code, inputs) != target)
            }
        }
    }

    /** Item 12: hint 2 goes through one example with real numbers and gives no code. */
    @Test
    fun hint2WorksOneExampleThroughWithoutCode() {
        for (lesson in stage2) {
            val hint = lesson.write.hints[1]
            assertTrue("Day ${lesson.day}: hint 2 has no numbers: $hint", hint.any { it.isDigit() })
            for (code in CODE_MARKS) {
                assertTrue("Day ${lesson.day}: hint 2 contains $code: $hint", code !in hint)
            }
        }
    }

    /** The eight Writes that were replaced, on their example test, as a person works them out by hand. */
    @Test
    fun theNewWritesPrintWhatTheirHintsWorkOut() {
        val examples = mapOf(
            17 to "704\n",
            18 to "6\n",
            22 to "105\n",
            23 to "16\n",
            25 to "*** 1\n*** 2\n",
            26 to "#.#\n.#.\n#.#\n",
            28 to "4 3 2 1 \n3 2 1 \n2 1 \n1 \n",
            29 to "*..\n.*.\n..*\n",
        )
        for ((number, expected) in examples) {
            val lesson = day(number)
            val write = lesson.write
            val report = TestLessons.grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
            val example = write.tests.indexOfFirst { it.example }
            assertEquals("Day $number", expected, report.results[example].expected)
        }
        // The edges that made each problem worth writing.
        fun output(number: Int, test: String): String {
            val lesson = day(number)
            val write = lesson.write
            val report = TestLessons.grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
            return report.results.single { it.testId == test }.expected
        }
        assertEquals("0\n", output(17, "t2"))
        assertEquals("021\n", output(17, "t4"))
        assertEquals("1\n", output(18, "t4"))
        assertEquals("7905853580625\n", output(22, "t4"))
        assertEquals("16\n", output(23, "t3"))
    }

    /** Every mistake of the replaced Writes is told its own `why`. */
    @Test
    fun everyMutantOfTheNewWritesIsRecognised() {
        val grader = TestLessons.grader
        for (lesson in listOf(17, 18, 22, 23, 25, 26, 28, 29).map(::day)) {
            val write = lesson.write
            for (mutant in write.mutants) {
                val code = Misconceptions.mutate(write.solution, mutant)!!
                val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
                assertTrue("Day ${lesson.day} ${mutant.id}: it fails a test", !report.passed)
                assertTrue("Day ${lesson.day} ${mutant.id}: it compiles", report.rejected.isEmpty())
                val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
                assertEquals("Day ${lesson.day} ${mutant.id}", mutant.id, feedback.misconceptionId)
                assertEquals("Day ${lesson.day} ${mutant.id}", mutant.why, feedback.why)
            }
        }
    }

    private fun inputNames(lesson: Lesson): Set<String> = lesson.write.tests.flatMap { test ->
        test.given.mapNotNull { DECLARATION.find(it)?.groupValues?.get(1) } + test.inputs.keys
    }.toSet()

    private fun blanked(code: List<String>, inputs: Set<String>): String {
        var text = code.joinToString("\n").replace(NUMBER, "#")
        for (name in inputs) text = text.replace(Regex("""\b${Regex.escape(name)}\b"""), "#")
        return text.lines().map { it.trim() }.filterNot { INPUT_DECLARATION.matches(it) }
            .joinToString(" ").split(Regex("""\s+""")).joinToString(" ")
    }

    private companion object {
        val NUMBER = Regex("""\b\d+\b""")
        val DECLARATION = Regex("""^\s*\w+\s+(\w+)\s*=""")
        val INPUT_DECLARATION = Regex("""(int|long) # = #;""")
        val CODE_MARKS = listOf(";", "{", "}", "System", "==", "<=", ">=", "++", "--", "+=", "-=", "&&", "||", "!=")
    }
}
