package com.javavisual.lesson

import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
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
 * Days 83 to 87 (M31), written to `docs/curriculum/stage-06.md`. The validator checks the form and the
 * JDK checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M31 recounted P6's step counts on the interpreter's real traces: every count below is the real one
 * (and equals the specification's), and `noteLandings` and `replayLandings` hold the step each note and
 * each replay lands on in the real trace (each was read against the narration of its step), so a change
 * to the step rules that moves one shows here. No note or replay had to move.
 */
class Stage6Days83To87Test {
    private val days = (1..5).map { TestLessons.lesson("java-s06-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(8, 8, 22), listOf(6, 9, 24), listOf(23)),
        Triple(listOf(19, 18, 26), listOf(16, 16), listOf(21)),
        Triple(listOf(17, 17, 19), listOf(15, 18), listOf(27)),
        Triple(listOf(6, 6, 9), listOf(7, 8, 8), listOf(24)),
        Triple(listOf(15, 20, 11), listOf(12, 9, 13), listOf(17)),
    )

    private val noteLandings = listOf(
        listOf(
            Land(1, "Declare", 5), Land(3, "Assign", 7), Land(4, "Assign", 8), Land(6, "Print", 10),
            Land(1, "Declare", 5), Land(6, "Print", 10),
            Land(2, "Declare", 6), Land(10, "Assign", 7), Land(18, "Condition", 6), Land(20, "Print", 10),
        ),
        listOf(
            Land(5, "Assign", 6), Land(14, "Assign", 6), Land(16, "Condition", 5),
            Land(4, "Declare", 5), Land(8, "Assign", 6), Land(15, "Condition", 5),
            Land(4, "Assign", 7), Land(12, "Print", 9), Land(15, "Assign", 11), Land(24, "Print", 13),
        ),
        listOf(
            Land(2, "Declare", 4), Land(6, "Assign", 7), Land(9, "Condition", 6), Land(12, "Condition", 6),
            Land(5, "Condition", 6), Land(9, "Assign", 7),
            Land(3, "Declare", 5), Land(8, "Assign", 9), Land(14, "Condition", 7),
        ),
        listOf(
            Land(2, "Declare", 6), Land(3, "Assign", 7), Land(4, "Print", 8),
            Land(2, "Declare", 6), Land(4, "Print", 8),
            Land(3, "Call", 2), Land(4, "Assign", 3), Land(5, "Assign", 4), Land(7, "Print", 11),
        ),
        listOf(
            Land(5, "Condition", 4), Land(12, "Return", 5),
            Land(14, "Condition", 4), Land(16, "Condition", 3), Land(17, "Return", 8),
            Land(7, "Condition", 5), Land(9, "Throw", 5),
        ),
    )

    private val replayLandings = listOf(
        listOf(Land(3, "Assign", 5), Land(4, "Print", 6), Land(4, "Print", 6), Land(4, "Return", 3), Land(7, "Print", 9), Land(19, "Assign", 5), Land(13, "Assign", 5)),
        listOf(Land(11, "Assign", 6), Land(13, "Declare", 8), Land(13, "Declare", 8)),
        listOf(Land(8, "Condition", 6), Land(13, "Assign", 7), Land(6, "Assign", 7)),
        listOf(Land(3, "Assign", 5), Land(4, "Assign", 6), Land(3, "Assign", 3), Land(3, "Assign", 3), Land(6, "Print", 10)),
        listOf(Land(9, "Return", 5), Land(6, "Return", 7), Land(10, "Condition", 5)),
    )

    private val predictAnswers = listOf(
        listOf("7 0 5", "13", "3 1"),
        listOf("3", "4.0"),
        listOf("0", "3"),
        listOf("0 14", "12", "1"),
        listOf("1", "-1", "10"),
    )

    private val traceCells = listOf(
        listOf(listOf("0", "7"), listOf("1", "4"), listOf("2", "1"), listOf("3", "-2")),
        listOf(listOf("5", "5"), listOf("-2", "3"), listOf("9", "12"), listOf("0", "12")),
        listOf(listOf("1", "6", "0"), listOf("2", "3", "2"), listOf("3", "3", "2"), listOf("4", "1", "4")),
        listOf(listOf("0", "1"), listOf("1", "3"), listOf("2", "6"), listOf("3", "10")),
        listOf(listOf("1", "-1"), listOf("2", "-1"), listOf("3", "2")),
    )

    /** Per Fix test: what the fixed code prints, and what the planted bug prints (null: it passes; "" with a crash: it stops). */
    private val fixOutputs = listOf(
        listOf("1 4 9\n" to "", "1\n" to "", "\n" to null),
        listOf("15\n" to "4\n", "0\n" to null, "24\n" to "3\n"),
        listOf("1\n" to "", "1\n" to "2\n", "0\n" to null),
        listOf("7 10\n" to "5 8\n", "0\n" to null, "0 1 2\n" to "1 2 3\n"),
        listOf("1\n" to null, "-1\n" to "", "-1\n" to ""),
    )

    /** The planted bugs that stop the run, per Fix test: the exception's message (null: it does not stop). */
    private val fixCrashes = listOf(
        listOf("Index 3 out of bounds for length 3", "Index 1 out of bounds for length 1", null),
        listOf(null, null, null),
        listOf("Index 5 out of bounds for length 3", null, null),
        listOf(null, null, null),
        listOf(null, "Index 3 out of bounds for length 3", "Index 0 out of bounds for length 0"),
    )

    private val writeOutputs = listOf(
        listOf("0 1 2 0 1 2 0\n", "0 1 2\n", "\n", "0 0 0 0\n", "0 1 0 1 0 1\n", "0 1 2 3 4\n"),
        listOf("10 2.5\n", "7 7.0\n", "0 0.0\n", "20 5.0\n", "14 2.8\n", "-7 -3.5\n"),
        listOf("7\n", "0\n", "8\n", "0\n", "9\n", "8\n"),
        listOf("2: 5 10 7 10\n", "0: 1 2\n", "0: 10 10\n", "2: 0 0\n", "2: -3 -2 -2\n", "1: 7\n"),
        listOf("3\n", "0\n", "-1\n", "-1\n", "2\n", "2\n"),
    )

    private val mutantFails = listOf(
        mapOf(
            "starts-at-1" to listOf("t1", "t2", "t4", "t5", "t6"), "divides" to listOf("t1", "t2", "t4", "t5", "t6"),
            "one-short" to listOf("t2", "t5", "t6"), "mod-n" to listOf("t1", "t4", "t5"),
        ),
        mapOf(
            "int-division" to listOf("t1", "t5", "t6"), "one-less" to listOf("t1", "t2", "t4", "t5", "t6"),
            "last-only" to listOf("t1", "t3", "t4", "t5", "t6"), "first-twice" to listOf("t1", "t2", "t3", "t4", "t5", "t6"),
        ),
        mapOf(
            "max-starts-at-0" to listOf("t3"), "min-starts-at-0" to listOf("t1", "t2", "t4", "t5", "t6"),
            "swapped" to listOf("t1", "t3", "t5", "t6"), "min-uses-greater" to listOf("t1", "t3", "t5", "t6"),
        ),
        mapOf(
            "at-least" to listOf("t3"), "wrong-way" to listOf("t1", "t4", "t5", "t6"),
            "below" to listOf("t1", "t2", "t4", "t5", "t6"), "no-count" to listOf("t1", "t4", "t5", "t6"),
        ),
        mapOf(
            "skips-box-0" to listOf("t2"), "forward" to listOf("t1", "t5", "t6"),
            "early-minus-1" to listOf("t2", "t6"), "value" to listOf("t1", "t2", "t5", "t6"),
        ),
    )

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Array basics", "Walking an array", "Largest and smallest", "Arrays are references", "Linear search"), days.map { it.title })
        assertEquals((83..87).toList(), days.map { it.day })
        assertEquals(listOf(6), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s02-l04" to "p2", "java-s06-l01" to "p1", "java-s06-l02" to "p1", "java-s05-l07" to "p1", "java-s06-l03" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(25, 20, 20, 25, 25), days.map { it.minutes })
        assertEquals(List(5) { 3 }, days.map { it.watch.size })
        assertEquals(listOf(3, 2, 2, 3, 3), days.map { it.predict.size })
        assertEquals(List(5) { 1 }, days.map { it.trace.size })
        assertEquals(List(5) { 3 }, days.map { it.fix.tests.size })
        assertEquals(List(5) { 6 }, days.map { it.write.tests.size })
        assertEquals(List(5) { 4 }, days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(5) { "functions" }, days.map { it.write.mode.name.lowercase() })
    }

    /** Each lesson marks the Predict item that a later lesson uses as its warm-up (Day 83 `p1`, Day 84 `p1`, Day 85 `p2`, Day 86 `p2`, Day 87 `p3`). */
    @Test
    fun theWarmUpItemsOfLaterLessonsAreMarked() {
        // Day 83 also marks `p2` since M35 (Day 97's warm-up), and Day 86 marks `p1` since M40 (Day 107's warm-up), so each ends with two marked items.
        assertEquals(listOf(listOf("p1", "p2"), listOf("p1"), listOf("p2"), listOf("p1", "p2"), listOf("p3")), days.map { l -> l.predict.filter { it.warmupOk }.map { it.id } })
        // Day 86's warm-up is Day 69's `p1`, which M31 marked (Day 69 has two marked items: `p1` for Day 86, `p2` for Day 70).
        val day69 = TestLessons.lesson("java-s05-l07")
        assertEquals(listOf("p1", "p2"), day69.predict.filter { it.warmupOk }.map { it.id })
    }

    @Test
    fun theLearnListShowsStageSixAfterStageFiveInOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s06" }
        assertEquals("s06", stage.id)
        assertEquals(6, stage.number)
        assertEquals("Arrays", stage.title)
        assertEquals((1..14).map { "java-s06-l%02d".format(it) }, stage.lessons) // Days 88 to 96 are M32 and M33's
        assertEquals((1..138).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    private fun programsOf(l: Lesson) = l.watch.map { it.id to (it.program to it.viz) } + l.predict.map { it.id to (it.program to it.viz) } + l.trace.map { it.id to (it.program to it.viz) }

    @Test
    fun everyProgramIsAWholeFileAndShowsTheBoxes() {
        for (lesson in days) {
            for ((id, pv) in programsOf(lesson)) {
                val (program, viz) = pv
                assertEquals(ProgramFrame.FILE, program.frame)
                val first = program.code.first()
                assertTrue("${lesson.id} $id: starts with the import or the class", first == "public class Main {" || first == "import java.util.Arrays;")
                assertTrue("${lesson.id} $id: boxes", viz.any { it is VizSpec.IndexedBoxes })
            }
            assertTrue("${lesson.id}: the Fix shows the boxes and the frames", lesson.fix.viz.any { it is VizSpec.IndexedBoxes } && VizSpec.StackFrames in lesson.fix.viz)
            assertTrue("${lesson.id}: the Write shows the boxes and the frames", lesson.write.viz.any { it is VizSpec.IndexedBoxes } && VizSpec.StackFrames in lesson.write.viz)
            // functions mode has no import line: no Fix code, solution or driver uses Arrays.
            val code = lesson.fix.code + lesson.fix.fixed + lesson.write.solution + lesson.fix.tests.flatMap { it.driver } + lesson.write.tests.flatMap { it.driver }
            assertTrue("${lesson.id}: no Arrays in functions mode", code.none { "Arrays" in it })
        }
    }

    /** Stack frames are on the programs with a method besides `main` (the specification's list), and only there. */
    @Test
    fun stackFramesAreOnTheProgramsWithAMethodBesidesMain() {
        val expected = setOf("java-s06-l01 p2", "java-s06-l04 w3", "java-s06-l04 p2", "java-s06-l04 p3", "java-s06-l05 w1", "java-s06-l05 w2", "java-s06-l05 p1", "java-s06-l05 p2")
        val actual = days.flatMap { l -> programsOf(l).filter { (_, pv) -> VizSpec.StackFrames in pv.second }.map { "${l.id} ${it.first}" } }.toSet()
        assertEquals(expected, actual)
        for (lesson in days) {
            for ((id, pv) in programsOf(lesson)) {
                val hasMethod = pv.first.code.any { it.trim().startsWith("static ") }
                assertEquals("${lesson.id} $id: a method besides main", hasMethod, "${lesson.id} $id" in expected)
            }
        }
    }

    /** Day 86 shows two names for one array as one row with both names (the user's decision of M30): `indexedBoxes(a, b)` on the aliasing programs. */
    @Test
    fun day86ShowsTwoNamesForOneArrayWithBothNamesInTheViewSpec() {
        val day86 = days[3]
        assertEquals(listOf(listOf("a", "b"), listOf("a", "b"), listOf("box", "b")), day86.watch.map { w -> w.viz.filterIsInstance<VizSpec.IndexedBoxes>().single().vars })
        assertEquals(listOf(listOf("p", "q"), listOf("a", "v"), listOf("a", "v")), day86.predict.map { p -> p.viz.filterIsInstance<VizSpec.IndexedBoxes>().single().vars })
        // Watch 1 is one array with two names: the trace of `b = a` really has one heap array for both variables.
        val trace = TestLessons.trace(day86.watch[0].program)
        val last = trace.steps.last { it.line == 8 }
        val refs = last.frames.last().scopes.flatMap { it.variables }.filter { it.name == "a" || it.name == "b" }.map { it.value }
        assertEquals(2, refs.size)
        assertEquals(refs[0], refs[1])
    }

    @Test
    fun everyProgramTakesTheNumberOfStepsOfTheSpecification() {
        for ((lesson, counts) in days.zip(stepCounts)) {
            assertEquals("${lesson.id} watch", counts.first, lesson.watch.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} predict", counts.second, lesson.predict.map { TestLessons.trace(it.program).steps.size })
            assertEquals("${lesson.id} trace", counts.third, lesson.trace.map { TestLessons.trace(it.program).steps.size })
        }
    }

    /** Output as the grader compares it: no trailing spaces on a line, no trailing empty lines. */
    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd(Char(10))

    private fun landings(refs: List<StepRef>, program: Program): List<Land> {
        val trace = TestLessons.trace(program)
        return refs.map { ref ->
            val step = trace.steps[requireNotNull(trace.find(ref)) { "no step for $ref" }]
            Land(step.index, step.eventName, step.line)
        }
    }

    /** Where each Watch note lands, in the real trace. Every one was read against its text (M31). */
    @Test
    fun everyWatchNoteLandsOnTheStepItDescribes() {
        for ((lesson, expected) in days.zip(noteLandings)) {
            val actual = lesson.watch.flatMap { w -> landings(w.notes.map { it.at }, w.program) }
            assertEquals(lesson.id, expected, actual)
        }
    }

    /** Where each wrong answer's replay lands, in the real trace. */
    @Test
    fun everyReplayLandsOnTheStepWhereThatThinkingBreaks() {
        for ((lesson, expected) in days.zip(replayLandings)) {
            val actual = lesson.predict.flatMap { p -> landings(p.wrong.map { it.replay }, p.program) }
            assertEquals(lesson.id, expected, actual)
        }
    }

    @Test
    fun thePredictAnswersAreTheOnesTheWrongAnswersAreWrongAbout() {
        for ((lesson, expected) in days.zip(predictAnswers)) {
            val answers = lesson.predict.map { norm(predictAnswer(it, TestLessons.trace(it.program))) }
            assertEquals(lesson.id, expected, answers)
            for (item in lesson.predict) {
                assertEquals("${lesson.id} ${item.id}: a one-line answer is typed", com.javavisual.lesson.model.InputKind.TEXT, item.input)
                assertFalse("${lesson.id} ${item.id}: no wrong answer is the answer", item.wrong.any { norm(it.answer) == norm(predictAnswer(item, TestLessons.trace(item.program))) })
            }
        }
    }

    /** The trace rows are the steps the prompt names, and the cells are the specification's. */
    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        for ((lesson, expected) in days.zip(traceCells)) {
            val item = lesson.trace[0]
            val key = traceTable(item, TestLessons.trace(item.program))
            assertEquals(lesson.id, expected, key.cells.map { row -> row.map { it.trim() } })
            assertTrue("${lesson.id}: 3 to 12 rows", key.cells.size in 3..12)
        }
    }

    /** Day 87's Watch 3 ends with the first crash of the course past the end, and says so. */
    @Test
    fun day87Watch3EndsWithArrayIndexOutOfBounds() {
        val watch3 = days[4].watch[2]
        assertEquals("crash:ArrayIndexOutOfBoundsException", watch3.program.ends)
        val outcome = TestLessons.trace(watch3.program).outcome as Outcome.Uncaught
        assertEquals("ArrayIndexOutOfBoundsException", outcome.typeName)
        assertEquals("Index 3 out of bounds for length 3", outcome.message)
        // No other Watch of the five lessons crashes.
        for (lesson in days) for (w in lesson.watch) if (w !== watch3) assertEquals("${lesson.id} ${w.id}", "normal", w.program.ends)
    }

    // ---- The Fix ----

    @Test
    fun theBuggyCodeOfEveryFixPrintsWhatTheSpecificationSaysAndTheFixedCodePasses() {
        for ((i, lesson) in days.withIndex()) {
            val expected = fixOutputs[i]
            val fix = lesson.fix
            val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
            val fixed = grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
            assertTrue("${lesson.id}: the fixed code passes every test", fixed.passed)
            assertEquals("${lesson.id}: what the fixed code prints", expected.map { norm(it.first) }, fixed.results.map { norm(it.actual) })
            assertEquals("${lesson.id}: what the planted bug prints", expected.map { norm(it.second ?: it.first) }, buggy.results.map { norm(it.actual) })
            assertEquals("${lesson.id}: the tests the planted bug fails", expected.map { it.second == null }, buggy.results.map { it.passed })
            val crashes = buggy.results.map { r -> (r.trace?.outcome as? Outcome.Uncaught)?.let { assertEquals("ArrayIndexOutOfBoundsException", it.typeName); it.message } }
            assertEquals("${lesson.id}: the planted bug's exceptions", fixCrashes[i], crashes)
        }
    }

    /** A planted bug that stops the run is told as a crash past the end, with the box numbers. */
    @Test
    fun aBugThatGoesPastTheEndIsToldWhichBoxAndHowManyBoxes() {
        val day83 = days[0]
        val buggy = grader.runTests(day83, day83.fix.mode, day83.fix.code, day83.fix.tests, day83.fix.fixed)
        val feedback = grader.explain(day83, buggy, emptyList(), day83.fix.fixed, day83.fix.tests)
        assertEquals("crash-index", feedback.misconceptionId)
        println("M31 day 83 crash feedback: ${feedback.headline} | ${feedback.why}")
        assertNotNull(feedback.why)
    }

    // ---- The Write ----

    @Test
    fun theSolutionPrintsWhatTheSpecificationSaysOnEveryTest() {
        for ((lesson, expected) in days.zip(writeOutputs)) {
            val write = lesson.write
            val report = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
            assertTrue("${lesson.id}: the solution passes every test", report.passed)
            assertEquals(lesson.id, expected.map { norm(it) }, report.results.map { norm(it.expected) })
        }
    }

    /** Every mistake is recognised, fails the tests the specification names, and returns its own `why`. */
    @Test
    fun everyMutantFailsTheNamedTestsAndReturnsItsWhy() {
        for ((lesson, expected) in days.zip(mutantFails)) {
            val write = lesson.write
            assertEquals(lesson.id, expected.keys.toList(), write.mutants.map { it.id })
            for (mutant in write.mutants) {
                val code = Misconceptions.mutate(write.solution, mutant)!!
                val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
                assertTrue("${lesson.id} ${mutant.id}: it compiles", report.rejected.isEmpty())
                assertEquals("${lesson.id} ${mutant.id}: the tests it fails", expected.getValue(mutant.id), report.results.filter { !it.passed }.map { it.testId })
                val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
                assertEquals("${lesson.id} ${mutant.id}", mutant.why, feedback.why)
                assertEquals("${lesson.id} ${mutant.id}", mutant.id, feedback.misconceptionId)
            }
        }
    }

    /** Extra acceptance of M26 to M33: no Write prompt in this stage shows a method signature. */
    @Test
    fun noWritePromptShowsAMethodSignature() {
        val typedParameter = Regex("""\w+\s*\(\s*(int|double|boolean|String)(\[\])*\s+\w+""")
        for (lesson in days) {
            val prompt = lesson.write.prompt.joinToString(" ")
            assertTrue("${lesson.id}: at most 4 lines", lesson.write.prompt.size <= 4)
            for (line in lesson.write.prompt) {
                assertTrue("${lesson.id}: a prompt line is at most 50 characters: $line", line.length <= 50)
                assertFalse("${lesson.id}: $line shows a parameter type", typedParameter.containsMatchIn(line))
                for (word in listOf("static", "void", "public", "return type")) {
                    assertFalse("${lesson.id}: '$word' in $line", Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(line))
                }
            }
            val words = if (lesson.day == 84) listOf("prints") else listOf("gives back")
            assertTrue("${lesson.id}: says what comes out: $prompt", words.any { it in prompt })
            for (header in lesson.write.solution.map { it.trim() }.filter { it.startsWith("static ") && it.endsWith("{") }) {
                assertFalse("${lesson.id}: the header $header", header.trimEnd('{').trim() in prompt)
            }
        }
    }

    /** Each Write that gives back a value has a test whose driver stores it in a variable of its type (the M25 finding). */
    @Test
    fun everyWriteThatGivesBackAValueHasATypedDriverLine() {
        val typed = Regex("""^(int|double|boolean|String|int\[\]) \w+ = \w+\(.*\);$""")
        for (lesson in days.filter { it.day != 84 }) {
            assertTrue("${lesson.id}: a test with a typed variable", lesson.write.tests.any { t -> t.driver.any { typed.matches(it.trim()) } })
        }
        // Day 83 and Day 86 type every test; Days 85 and 87 type the last one (the outputs and the failing tests are as specified).
        assertTrue(days[0].write.tests.all { t -> typed.matches(t.driver.first().trim()) })
        assertTrue(days[3].write.tests.all { t -> t.driver.any { typed.matches(it.trim()) } })
        assertEquals(listOf("int s = spread(a);"), days[2].write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) })
        assertEquals(listOf("int i = lastIndex(a, 5);"), days[4].write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) })
    }

    // ---- The mistakes a typed driver line catches ----

    private fun rejectedOnTheDriver(lesson: Lesson, code: List<String>): Feedback {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue(report.results.isEmpty())
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size + 1)
        return grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    @Test
    fun aWrongReturnTypeOnDays83To87IsToldTheReturnType() {
        // Day 83: an int where an array is needed.
        val day83 = rejectedOnTheDriver(
            days[0],
            listOf("static int cycle(int n, int k) {", "    int a = n % k;", "    return a;", "}"),
        )
        assertEquals("wrong-return-type", day83.misconceptionId)
        println("M31 day 83 return type: ${day83.why}")
        // Day 85: a double where an int is needed.
        val day85 = rejectedOnTheDriver(
            days[2],
            listOf(
                "static double spread(int[] a) {",
                "    int max = a[0];",
                "    int min = a[0];",
                "    for (int x : a) {",
                "        if (x > max) {",
                "            max = x;",
                "        }",
                "        if (x < min) {",
                "            min = x;",
                "        }",
                "    }",
                "    return max - min;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", day85.misconceptionId)
        println("M31 day 85 return type: ${day85.why}")
        // Day 87: a boolean where a box number is needed.
        val day87 = rejectedOnTheDriver(
            days[4],
            listOf(
                "static boolean lastIndex(int[] a, int x) {",
                "    for (int i = a.length - 1; i >= 0; i--) {",
                "        if (a[i] == x) {",
                "            return true;",
                "        }",
                "    }",
                "    return false;",
                "}",
            ),
        )
        assertEquals("wrong-return-type", day87.misconceptionId)
        println("M31 day 87 return type: ${day87.why}")
    }

    @Test
    fun aMethodThatPrintsWhereAValueIsNeededIsToldPrintingIsNotReturning() {
        val day85 = days[2]
        val code = listOf("static void spread(int[] a) {", "    System.out.println(a[0]);", "}")
        val report = grader.runTests(day85, day85.write.mode, code, day85.write.tests, day85.write.solution)
        val feedback = grader.explain(day85, report, day85.write.mutants, day85.write.solution, day85.write.tests)
        assertEquals("prints-instead-of-returns", feedback.misconceptionId)
    }

    // ---- Lesson-specific checks ----

    /** Day 84's Write prints both numbers and gives back nothing (no typed line to check); Day 86's `cap` changes the caller's array. */
    @Test
    fun day86TheSolutionChangesTheCallersArrayAndAMethodThatCopiesItDoesNot() {
        val day86 = days[3]
        val copying = listOf(
            "static int cap(int[] a, int limit) {",
            "    int[] b = new int[a.length];",
            "    int count = 0;",
            "    for (int i = 0; i < a.length; i++) {",
            "        b[i] = a[i];",
            "        if (b[i] > limit) {",
            "            b[i] = limit;",
            "            count++;",
            "        }",
            "    }",
            "    return count;",
            "}",
        )
        val report = grader.runTests(day86, day86.write.mode, copying, day86.write.tests, day86.write.solution)
        assertTrue(report.rejected.isEmpty())
        // The count is right, the array printed by the driver is not: it fails every test that changes a value.
        assertEquals(listOf("t1", "t4", "t5", "t6"), report.results.filter { !it.passed }.map { it.testId })
    }

    @Test
    fun day87SearchGivesBackMinusOneOnlyAfterTheLoopAndTheEmptyArrayIsFine() {
        val day87 = days[4]
        val report = grader.runTests(day87, day87.write.mode, day87.write.solution, day87.write.tests, day87.write.solution)
        assertTrue(report.passed)
        assertEquals("-1", norm(report.results[3].actual))
    }
}
