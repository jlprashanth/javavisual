package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.Lesson
import com.javavisual.trace.WriteMode
import com.javavisual.trace.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The quality bar of LESSON_FORMAT section 12 where a test can check it (M18 parts 2 and 3).
 * Item 7 (the Write is new), item 12 (hint 2 works one example through, without code), the rule of
 * the P milestones that no Write repeats another lesson's Write, the 50-character limit of a Write
 * prompt line, and the Writes that were replaced because an earlier phase already showed them.
 *
 * Items 7 and 12 cover every lesson after Stage 1 (every stage that is ever added, as soon as its
 * lessons are in `course.json`), and Day 4, the one Stage 1 lesson whose hint 2 was rewritten. The
 * other Stage 1 hints are still pseudocode.
 */
class QualityBarTest {
    private val all = LessonJson.parseCourse(TestLessons.courseText).lessonIds.map { TestLessons.lesson(it) }
    private val afterStage1 = all.filter { it.stage > 1 }
    private val stage2 = afterStage1.filter { it.stage == 2 }

    private fun day(number: Int) = all.single { it.day == number }

    /**
     * Item 7. A Write is not new when a program shown earlier in the lesson solves it once its
     * fixed numbers are replaced by the Write's inputs (Day 23's Write was its Watch 2 with n).
     * Compared with every number and every input name blanked out.
     */
    @Test
    fun noWriteIsAProgramShownEarlierInItsLesson() {
        assertEquals(20, stage2.size)
        for (lesson in afterStage1) {
            val inputs = inputNames(lesson)
            val target = blanked(withoutFrame(lesson), inputs)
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
        for (lesson in afterStage1 + day(4)) {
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
            17 to "5\n",
            18 to "6\n",
            22 to "105\n",
            23 to "16\n",
            25 to "*** 1\n*** 2\n",
            26 to "#.#\n.#.\n#.#\n",
            28 to "1 2 3 4 \n4 6 8 \n9 12 \n16 \n",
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
        assertEquals("1\n", output(17, "t2"))
        assertEquals("4\n", output(17, "t4"))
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

    /**
     * The rule of the P milestones: no Write repeats an earlier lesson's Write. Two Writes are the
     * same problem when their solutions are the same program once every number and input name is
     * blanked out (Day 22's powers and a later lesson's powers would be).
     */
    @Test
    fun noWriteRepeatsAnotherLessonsWrite() {
        val seen = HashMap<String, Lesson>()
        for (lesson in all) {
            val key = blanked(withoutFrame(lesson), inputNames(lesson))
            val earlier = seen.put(key, lesson)
            assertTrue("Day ${lesson.day}'s Write is Day ${earlier?.day}'s Write", earlier == null)
        }
    }

    /**
     * Day 82's Write is a whole file of three methods. Its program is compared with `isPrime` and
     * `reverse` kept, and only the class line and `main`'s frame taken away; a `file` solution with
     * `main` alone is compared exactly as before (the first two lines and the last two dropped).
     */
    @Test
    fun aFileSolutionWithMethodsBesideMainIsComparedWithItsMethods() {
        val day82 = day(82)
        assertEquals(WriteMode.FILE, day82.write.mode)
        val compared = withoutFrame(day82)
        assertTrue("isPrime is kept", "    static boolean isPrime(int n) {" in compared)
        assertTrue("reverse is kept", "    static int reverse(int n) {" in compared)
        assertTrue("main's statements are kept", "        System.out.println();" in compared)
        assertTrue("the class line is dropped", compared.none { it.startsWith("public class") })
        assertTrue("main's header is dropped", compared.none { "String[] args" in it })
        assertEquals(day82.write.solution.size - 4, compared.size)
        // Day 120's whole program has classes beside main (M42): they are kept, and only the class line and main's frame are dropped.
        val day120 = withoutFrame(day(120))
        assertTrue("Vehicle is kept", "abstract class Vehicle {" in day120)
        assertTrue("Car is kept", "class Car extends Vehicle {" in day120)
        assertTrue("main's header is dropped", day120.none { "String[] args" in it })
        val mainAlone = all.filter { it.write.mode == WriteMode.FILE && it.write.solution.count { l -> l.trim().startsWith("static ") && l.trim().endsWith("{") } == 0 && it.write.solution.none { l -> l.startsWith("class ") || l.startsWith("abstract class ") } }
        assertTrue("some Write is a file with main alone", mainAlone.isNotEmpty())
        for (lesson in mainAlone) {
            assertEquals("Day ${lesson.day}", withoutImports(lesson.write.solution).drop(2).dropLast(2), withoutFrame(lesson))
        }
    }

    /** T17's Write is a TypeScript file: its frame is only the input declarations, which are taken away; everything else is compared. */
    @Test
    fun aTypeScriptFileSolutionIsComparedWithoutItsInputDeclarations() {
        val t17 = TsLessons.lesson("typescript-s01-l17")
        assertEquals(WriteMode.FILE, t17.write.mode)
        val compared = withoutFrame(t17)
        assertEquals(t17.write.solution.size - 2, compared.size)
        assertTrue(compared.none { it.startsWith("const steps") || it.startsWith("const broken") })
        assertTrue("async function run(): Promise<void> {" in compared)
        assertTrue("the Write is not an earlier program of its lesson", (t17.watch.map { it.program.code } + t17.predict.map { it.program.code }).none { blanked(it, setOf("steps", "broken")) == blanked(compared, setOf("steps", "broken")) })
    }

    /**
     * A prompt line of 56 characters ran to a second line on the Pixel 6 (M17), so no line of any
     * stage may be longer than 50: the limit is kept clearly under it, so wide letters still fit.
     */
    @Test
    fun noWritePromptLineRunsToASecondLineOnThePhone() {
        for (lesson in all) {
            for (line in lesson.write.prompt) {
                assertTrue("Day ${lesson.day}: a prompt line of ${line.length} characters: $line", line.length <= PROMPT_LINE_LIMIT)
            }
        }
    }

    /**
     * The Write's program as it is compared: in `file` mode without the class line, its closing
     * brace, and the frame of `main` (its header and its closing brace), wherever `main` is. A solution
     * with methods besides `main` (Day 82's `isPrime` and `reverse`) keeps all of them; one with
     * `main` alone loses exactly what it lost before (the first two lines and the last two).
     */
    private fun withoutFrame(lesson: Lesson): List<String> {
        val solution = withoutImports(lesson.write.solution)
        if (lesson.write.mode != WriteMode.FILE) return solution
        // TypeScript (T17): a file has no main and no class line. Its frame is only the top-level declarations of the inputs.
        if (lesson.language == LanguageId.TYPESCRIPT.id) {
            val inputs = lesson.write.tests.flatMap { it.inputs.keys }.toSet()
            return solution.filterNot { line -> inputs.any { Regex("""^(const|let) ${Regex.escape(it)}\b""").containsMatchIn(line) } }
        }
        val header = solution.indexOfFirst { it.trim() == MAIN_HEADER }
        require(header >= 0) { "Day ${lesson.day}: no main in the Write's solution" }
        val indent = solution[header].takeWhile { it == ' ' }
        val close = (header + 1 until solution.size).first { solution[it] == "$indent}" }
        return solution.filterIndexed { i, line -> i != header && i != close && !CLASS_FRAME.matches(line) }
    }

    /** Day 132's whole file starts with `import java.util.*;` and a blank line (M47): neither is part of the problem. */
    private fun withoutImports(code: List<String>): List<String> {
        val imports = code.takeWhile { it.startsWith("import ") }.size
        return if (imports == 0) code else code.drop(imports).dropWhile { it.isEmpty() }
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
        const val PROMPT_LINE_LIMIT = 50
        const val MAIN_HEADER = "public static void main(String[] args) {"
        /** The class line and the brace that closes it: the only lines with no indent. */
        val CLASS_FRAME = Regex("""^(public class Main \{|\})$""")
        val CODE_MARKS = listOf(";", "{", "}", "System", "==", "<=", ">=", "++", "--", "+=", "-=", "&&", "||", "!=")
    }
}
