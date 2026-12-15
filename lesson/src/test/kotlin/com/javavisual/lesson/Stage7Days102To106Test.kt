package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.AskKind
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.Outcome
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 102 to 106 (M36), written to `docs/curriculum/stage-07.md`. The validator checks the form and the JDK
 * checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M35 recounted P7's step counts on the interpreter's real traces (dumped by a temporary test, removed):
 * all 15 Watch, 12 Predict and 5 Trace programs take exactly the specification's number of steps (with
 * the recount for a statement that is only a reading call, Day 98), every note and replay was read against
 * the narration of the step it lands on, and none had to move. `noteLandings` and `replayLandings` hold
 * the step each lands on in the real trace.
 */
/**
 * Days 102 to 106 (M36), written to `docs/curriculum/stage-07.md`. The validator checks the form and the JDK checks every
 * output (V13); this holds what the specification says that no rule reads.
 *
 * M36 recounted P7's step counts on the interpreter's real traces: all 15 Watch, 14 Predict and 5 Trace programs take
 * exactly the specification's number of steps, and every note, replay and trace row lands on the step the
 * specification means. `noteLandings` and `replayLandings` hold the step each lands on in the real trace.
 */
class Stage7Days102To106Test {
    private val days = (6..10).map { TestLessons.lesson("java-s07-l%02d".format(it)) }
    private val grader = TestLessons.grader

    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(Triple(listOf(48, 31, 20), listOf(58, 16), listOf(36)), Triple(listOf(8, 39, 39), listOf(5, 6), listOf(39)), Triple(listOf(15, 15, 16), listOf(4, 15), listOf(23)), Triple(listOf(8, 113, 31), listOf(5, 43), listOf(38)), Triple(listOf(27, 29, 9), listOf(27, 22, 8), listOf(27)))
    private val noteLandings = listOf(listOf(Land(6, "Condition", 7), Land(11, "Condition", 7), Land(46, "Print", 11), Land(2, "Declare", 4), Land(6, "Assign", 7), Land(10, "Assign", 7), Land(29, "Print", 9), Land(17, "Declare", 6), Land(18, "Throw", 7)), listOf(Land(2, "Declare", 4), Land(4, "Print", 6), Land(5, "Print", 7), Land(6, "Print", 8), Land(6, "Condition", 7), Land(11, "Assign", 8), Land(37, "Print", 11), Land(11, "Assign", 8), Land(37, "Print", 11)), listOf(Land(2, "Declare", 4), Land(8, "Print", 6), Land(13, "Condition", 5), Land(3, "Declare", 5), Land(11, "Print", 6), Land(5, "Assign", 6), Land(14, "Print", 8)), listOf(Land(1, "Declare", 5), Land(3, "Op", 7), Land(6, "Print", 10), Land(6, "Assign", 7), Land(7, "Assign", 8), Land(111, "Print", 16), Land(20, "Declare", 8), Land(23, "Condition", 10), Land(27, "Assign", 11)), listOf(Land(3, "Declare", 5), Land(10, "Assign", 7), Land(14, "Assign", 9), Land(25, "Print", 12), Land(14, "Print", 9), Land(27, "Print", 13), Land(3, "Print", 5), Land(6, "Op", 7), Land(7, "Print", 8)))
    private val replayLandings = listOf(listOf(Land(56, "Print", 10), Land(5, "Condition", 6), Land(5, "Assign", 6), Land(14, "Print", 8)), listOf(Land(3, "Print", 5), Land(3, "Print", 5), Land(3, "Assign", 5), Land(4, "Print", 6)), listOf(Land(2, "Print", 4), Land(2, "Print", 4), Land(4, "Assign", 5), Land(13, "Print", 7)), listOf(Land(2, "Op", 6), Land(29, "Condition", 10), Land(39, "Assign", 11)), listOf(Land(14, "Assign", 9), Land(6, "Assign", 7), Land(9, "Assign", 7), Land(19, "Assign", 10), Land(3, "Op", 5), Land(3, "Op", 5)))
    private val predictAnswers = listOf(listOf("3", "2 1 0"), listOf("M 12 n", "43"), listOf("3 5 n", "a1-bb2-ccc3"), listOf("opst", "e"), listOf("2", "pqr", "121x1"))
    private val traceCells = listOf(listOf(listOf("0", "'a'", "1"), listOf("2", "'c'", "2"), listOf("3", "'a'", "3"), listOf("4", "'b'", "4")), listOf(listOf("'G'", "1", "0"), listOf("'2'", "1", "1"), listOf("'U'", "2", "1")), listOf(listOf("0", "\"to\"", "2"), listOf("1", "\"be\"", "4"), listOf("2", "\"or\"", "6"), listOf("3", "\"not\"", "9")), listOf(listOf("0", "'b'", "\"b\""), listOf("1", "'a'", "\"ba\""), listOf("2", "'n'", "\"ban\"")), listOf(listOf("1", "2"), listOf("2", "1"), listOf("3", "2"), listOf("4", "3"), listOf("5", "1")))
    private val fixOutputs = listOf(listOf("a" to "b", "o" to null, "a" to "e"), listOf("3" to "51", "-1" to null, "7" to "55", "4" to "52"), listOf("the QUICK fox" to "", "a" to null, "JUMPS OVER LAZY DOGS" to ""), listOf("i" to "-", "-" to null, "a" to null), listOf("3" to "2", "1" to null, "2" to null, "4" to "3"))
    private val writeOutputs = listOf(listOf("abcfgijkmnpqstuvxyz", "", "abcdefghijklmnopqrstuvwxyz", "z", "bcdefghijklmnopqrstuvwxy", "defghijklmnopqrstuvwxyz"), listOf("123", "0", "0", "7", "9", "2026", "999"), listOf("ih uoy", "enots", "a b c", "avaj si nuf", "level pu", "ba dc fe"), listOf("b", "-", "-", "a", "b", "d", "z"), listOf("a3b2", "a1", "a1b1c1", "z4", "a2b2a2", "a1b11c1"))
    private val mutantFails = listOf(mapOf("present" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "no-cast" to listOf("t1", "t3", "t4", "t5", "t6"), "stops-at-y" to listOf("t1", "t3", "t4", "t6"), "skips-a" to listOf("t1", "t3")), mapOf("codes" to listOf("t1", "t4", "t5", "t6", "t7"), "adds" to listOf("t1", "t6", "t7"), "from-the-right" to listOf("t1", "t4", "t6"), "skips-first" to listOf("t6", "t7")), mapOf("not-stored" to listOf("t1", "t2", "t4", "t5", "t6"), "no-spaces" to listOf("t1", "t3", "t4", "t5", "t6"), "whole-text" to listOf("t1", "t3", "t4", "t5", "t6"), "skips-first" to listOf("t1", "t2", "t4", "t6")), mapOf("marks-first" to listOf("t1", "t2", "t5", "t7"), "never-marks" to listOf("t1", "t4", "t5", "t6", "t7"), "from-the-right" to listOf("t6"), "skips-first" to listOf("t4", "t6")), mapOf("no-last-run" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "letter-i" to listOf("t1", "t3", "t5", "t6"), "restart-0" to listOf("t1", "t3", "t5", "t6"), "adds-codes" to listOf("t1", "t3", "t5", "t6"), "never-restarts" to listOf("t1", "t5", "t6")))

    private fun programsOf(l: Lesson) = l.watch.map { it.id to (it.program to it.viz) } + l.predict.map { it.id to (it.program to it.viz) } + l.trace.map { it.id to (it.program to it.viz) }

    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd(Char(10))

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Counting characters", "Character arithmetic", "Words", "Classic problems", "Stage 7 finale: compress a String"), days.map { it.title })
        assertEquals((102..106).toList(), days.map { it.day })
        assertEquals(listOf(7), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s06-l06" to "p1", "java-s03-l16" to "p2", "java-s07-l03" to "p1", "java-s07-l06" to "p2", "java-s07-l04" to "p1"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(25, 25, 25, 25, 30), days.map { it.minutes })
        assertEquals(List(5) { 3 }, days.map { it.watch.size })
        assertEquals(listOf(2, 2, 2, 2, 3), days.map { it.predict.size })
        assertEquals(List(5) { 1 }, days.map { it.trace.size })
        assertEquals(listOf(3, 4, 3, 3, 4), days.map { it.fix.tests.size })
        assertEquals(listOf(6, 7, 6, 7, 6), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 5), days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(4) { "functions" } + "file", days.map { it.write.mode.name.lowercase() })
    }

    @Test
    fun theWarmUpItemsAreMarked() {
        assertEquals(listOf("p2", "p1", "p1", "p2", "p2"), days.map { l -> l.predict.single { it.warmupOk }.id })
        // The items these days use as their warm-ups are marked, in their own files.
        for ((lesson, item) in days.map { d -> d.warmup!!.let { it.lesson to it.item } }) {
            assertTrue("$lesson $item", TestLessons.lesson(lesson).predict.single { it.id == item }.warmupOk)
        }
    }

    @Test
    fun theLearnListHoldsDays102To106InStageSeven() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s07" }
        assertEquals((1..10).map { "java-s07-l%02d".format(it) }, stage.lessons)
        assertEquals(course.stages[course.stages.size - 4], stage)
        assertEquals((1..138).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyProgramIsAWholeFileWithBoxesOrTheCharGrid() {
        for (lesson in days) {
            for ((id, pv) in programsOf(lesson)) {
                val (program, viz) = pv
                assertEquals(ProgramFrame.FILE, program.frame)
                assertTrue("${lesson.id} $id", program.code.first() == "public class Main {" || program.code.first() == "import java.util.Arrays;")
                assertTrue("${lesson.id} $id: boxes or the char grid", viz.any { it is VizSpec.IndexedBoxes || it is VizSpec.CharGrid })
                assertFalse("${lesson.id} $id: a method besides main", program.code.any { it.trim().startsWith("static ") })
            }
            assertTrue("${lesson.id}: the Fix shows the frames", VizSpec.StackFrames in lesson.fix.viz)
            assertTrue("${lesson.id}: the Write shows the frames or is a whole file", VizSpec.StackFrames in lesson.write.viz || lesson.write.mode.name == "FILE")
        }
        val functionsCode = days.take(4).flatMap { it.fix.code + it.fix.fixed + it.write.solution } + days[4].fix.code + days[4].fix.fixed
        assertTrue("no import or Arrays in functions mode", functionsCode.none { "Arrays" in it || it.startsWith("import") })
        // Only Day 105's Watch 1 and p1 use Arrays, and they import it.
        val withArrays = days.flatMap { l -> programsOf(l).filter { (_, pv) -> pv.first.code.any { "Arrays" in it } }.map { l.id + " " + it.first } }
        assertEquals(listOf("java-s07-l09 w1", "java-s07-l09 p1"), withArrays)
    }

    @Test
    fun day103WatchOneAndItsPredictsShowTheCharGrid() {
        val l = days[1]
        assertTrue(VizSpec.CharGrid in l.watch[0].viz)
        assertTrue(VizSpec.CharGrid in l.predict[0].viz)
        assertTrue(VizSpec.CharGrid in l.predict[1].viz)
        assertFalse(VizSpec.CharGrid in l.watch[1].viz)
    }

    @Test
    fun everyProgramTakesTheNumberOfStepsOfTheSpecification() {
        for ((lesson, counts) in days.zip(stepCounts)) {
            assertEquals("${lesson.id} watch", counts.first, lesson.watch.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} predict", counts.second, lesson.predict.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} trace", counts.third, lesson.trace.map { TestLessons.trace(it.program).steps.size })
        }
    }

    private fun landings(refs: List<StepRef>, program: Program): List<Land> {
        val trace = TestLessons.trace(program)
        return refs.map { ref ->
            val step = trace.steps[requireNotNull(trace.find(ref)) { "no step for $ref" }]
            Land(step.index, step.eventName, step.line)
        }
    }

    @Test
    fun everyWatchNoteLandsOnTheStepItDescribes() {
        for ((lesson, expected) in days.zip(noteLandings)) {
            assertEquals(lesson.id, expected, lesson.watch.flatMap { w -> landings(w.notes.map { it.at }, w.program) })
        }
    }

    @Test
    fun everyReplayLandsOnTheStepWhereThatThinkingBreaks() {
        for ((lesson, expected) in days.zip(replayLandings)) {
            assertEquals(lesson.id, expected, lesson.predict.flatMap { p -> landings(p.wrong.map { it.replay }, p.program) })
        }
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        for ((lesson, expected) in days.zip(predictAnswers)) {
            assertEquals(lesson.id, expected, lesson.predict.map { norm(predictAnswer(it, TestLessons.trace(it.program))) })
            for (item in lesson.predict) {
                assertEquals(InputKind.TEXT, item.input)
                assertFalse(item.wrong.any { norm(it.answer) == norm(predictAnswer(item, TestLessons.trace(item.program))) })
            }
        }
    }

    @Test
    fun day106P1AsksHowManyTimesLine9Assigns() {
        val ask = days[4].predict[0].ask
        assertEquals(AskKind.COUNT, ask.kind)
        assertEquals(9, ask.line)
        assertEquals("2", norm(predictAnswer(days[4].predict[0], TestLessons.trace(days[4].predict[0].program))))
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        for ((lesson, expected) in days.zip(traceCells)) {
            val item = lesson.trace[0]
            val key = traceTable(item, TestLessons.trace(item.program))
            assertEquals(lesson.id, expected, key.cells.map { row -> row.map { it.trim() } })
        }
    }

    /** Day 103's and Day 106's tables take a row when either of two lines runs. */
    @Test
    fun day103AndDay106TraceRowsUseTwoLines() {
        assertEquals(listOf(9, 11), days[1].trace[0].rows.lines)
        assertEquals(listOf(7, 9), days[4].trace[0].rows.lines)
    }

    /** Only Day 102's Watch 3 crashes, and it says so; the JDK's message is the interpreter's. */
    @Test
    fun onlyDay102Watch3CrashesWithTheJdksMessage() {
        for (lesson in days) for (w in lesson.watch) {
            assertEquals("${lesson.id} ${w.id}", if (lesson.id == "java-s07-l06" && w.id == "w3") "crash:ArrayIndexOutOfBoundsException" else "normal", w.program.ends)
        }
        val outcome = TestLessons.trace(days[0].watch[2].program).outcome as Outcome.Uncaught
        assertEquals("ArrayIndexOutOfBoundsException", outcome.typeName)
        assertEquals("Index -65 out of bounds for length 26", outcome.message)
    }

    @Test
    fun theBuggyCodeOfEveryFixPrintsWhatTheSpecificationSaysAndTheFixedCodePasses() {
        for ((i, lesson) in days.withIndex()) {
            val expected = fixOutputs[i]
            val fix = lesson.fix
            val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
            val fixed = grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
            assertTrue("${lesson.id}: the fixed code passes every test", fixed.passed)
            assertEquals(expected.map { norm(it.first) }, fixed.results.map { norm(it.actual) })
            assertEquals(expected.map { it.second == null }, buggy.results.map { it.passed })
            if (i != 2) assertEquals(expected.map { norm(it.second ?: it.first) }, buggy.results.map { norm(it.actual) })
        }
    }

    /** Day 104's planted bug stops with the JDK's message on tests 1 and 3 and passes test 2. */
    @Test
    fun day104ThePlantedBugCrashesWithTheJdksMessages() {
        val lesson = days[2]
        val buggy = grader.runTests(lesson, lesson.fix.mode, lesson.fix.code, lesson.fix.tests, lesson.fix.fixed)
        val messages = buggy.results.map { (it.trace?.outcome as? Outcome.Uncaught)?.let { o -> o.typeName + ": " + o.message } }
        assertEquals(listOf("ArrayIndexOutOfBoundsException: Index 3 out of bounds for length 3", null, "ArrayIndexOutOfBoundsException: Index 4 out of bounds for length 4"), messages)
    }

    @Test
    fun theSolutionPrintsWhatTheSpecificationSaysOnEveryTest() {
        for ((lesson, expected) in days.zip(writeOutputs)) {
            val write = lesson.write
            val report = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
            assertTrue("${lesson.id}: the solution passes every test", report.passed)
            assertEquals(lesson.id, expected, report.results.map { norm(it.expected) })
        }
    }

    @Test
    fun everyMutantFailsTheNamedTestsAndReturnsItsWhy() {
        for ((lesson, expected) in days.zip(mutantFails)) {
            val write = lesson.write
            assertEquals(lesson.id, expected.keys.toList(), write.mutants.map { it.id })
            for (mutant in write.mutants) {
                val code = Misconceptions.mutate(write.solution, mutant)!!
                val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
                assertTrue("${lesson.id} ${mutant.id}: it compiles", report.rejected.isEmpty())
                assertEquals("${lesson.id} ${mutant.id}", expected.getValue(mutant.id), report.results.filter { !it.passed }.map { it.testId })
                val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
                assertEquals("${lesson.id} ${mutant.id}", mutant.why, feedback.why)
                assertEquals("${lesson.id} ${mutant.id}", mutant.id, feedback.misconceptionId)
            }
        }
    }

    /** Day 104's `not-stored` is a statement that starts with `new` (a parser fix of M36); Day 105's `marks-first` edits two lines. */
    @Test
    fun theTwoLineAndTheNewStatementMutants() {
        val m = days[2].write.mutants.single { it.id == "not-stored" }
        assertTrue(Misconceptions.mutate(days[2].write.solution, m)!!.any { it.trim() == "new StringBuilder(w[i]).reverse();" })
        val two = days[3].write.mutants.single { it.id == "marks-first" }
        assertNotNull(two.also)
        assertEquals(8, two.line)
        assertEquals("", two.replace)
        assertEquals(1, days.flatMap { it.write.mutants }.count { it.also != null })
        val noLast = days[4].write.mutants.single { it.id == "no-last-run" }
        assertFalse(Misconceptions.mutate(days[4].write.solution, noLast)!!.any { "s.length() - 1" in it })
    }

    @Test
    fun noWritePromptShowsAMethodSignature() {
        val typedParameter = Regex("""\w+\s*\(\s*(int|double|boolean|String|char)(\[\])*\s+\w+""")
        for (lesson in days) {
            val prompt = lesson.write.prompt.joinToString(" ")
            assertTrue("${lesson.id}: at most 4 lines", lesson.write.prompt.size <= 4)
            for (line in lesson.write.prompt) {
                assertTrue("${lesson.id}: at most 50 characters: $line", line.length <= 50)
                assertFalse("${lesson.id}: $line shows a parameter type", typedParameter.containsMatchIn(line))
            }
            for (header in lesson.write.solution.map { it.trim() }.filter { it.startsWith("static ") && it.endsWith("{") }) {
                assertFalse("${lesson.id}: the header $header", header.trimEnd('{').trim() in prompt)
            }
        }
    }

    /** The four `functions` Writes have a test whose driver stores the value in a variable of its type (the M25 finding). */
    @Test
    fun everyFunctionsWriteHasATypedDriverLine() {
        val typed = Regex("""^(int|String|char) \w+ = \w+\(.*\);$""")
        for (lesson in days.take(4)) {
            val lines = lesson.write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) }
            assertEquals("${lesson.id}: one typed driver line", 1, lines.size)
        }
    }

    private fun rejectedOnTheDriver(lesson: Lesson, code: List<String>): Feedback {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size + 1)
        return grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    @Test
    fun aWrongReturnTypeIsToldTheReturnType() {
        val wrong = listOf(
            listOf("static int missing(String s) {", "    return s.length();", "}"),
            listOf("static boolean number(String s) {", "    return s.length() > 0;", "}"),
            listOf("static int mirror(String s) {", "    return s.length();", "}"),
            listOf("static boolean firstAgain(String s) {", "    return s.length() > 0;", "}"),
        )
        for ((lesson, code) in days.take(4).zip(wrong)) {
            assertEquals(lesson.id, "wrong-return-type", rejectedOnTheDriver(lesson, code).misconceptionId)
        }
    }

    /** Day 106 is a whole program in `file` mode; its inputs replace the initializer of `s`. */
    @Test
    fun day106IsAFileWriteWithAStringInput() {
        val write = days[4].write
        assertEquals("FILE", write.mode.name)
        assertTrue(write.tests.all { it.inputs.keys == setOf("s") })
        assertEquals("a1b11c1", norm(grader.runTests(days[4], write.mode, write.solution, write.tests, write.solution).results[5].actual))
    }

    /** Day 102's test 2 has every letter, and test 3 an empty text: the first prints an empty line. */
    @Test
    fun day102TheEmptyAnswerAndTheFullAlphabet() {
        val write = days[0].write
        val report = grader.runTests(days[0], write.mode, write.solution, write.tests, write.solution)
        assertEquals("", norm(report.results[1].actual))
        assertEquals("abcdefghijklmnopqrstuvwxyz", norm(report.results[2].actual))
    }
}
