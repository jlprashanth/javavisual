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
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 93 to 96 (M33), written to `docs/curriculum/stage-06.md`. The validator checks the form and the
 * JDK checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M33 recounted P6's step counts on the interpreter's real traces: every count below is the real one
 * (and equals the specification's), and `noteLandings` and `replayLandings` hold the step each note and
 * each replay lands on in the real trace (each was read against the narration of its step). No note,
 * replay or trace row had to move.
 */
class Stage6Days93To96Test {
    private val days = (11..14).map { TestLessons.lesson("java-s06-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(18, 24, 24), listOf(21, 24), listOf(21)),
        Triple(listOf(33, 38, 54), listOf(4, 16), listOf(34)),
        Triple(listOf(33, 21, 56), listOf(37, 16), listOf(30)),
        Triple(listOf(20, 20, 26), listOf(19, 17), listOf(26)),
    )

    private val noteLandings = listOf(
        listOf(Land(7, "Declare", 9), Land(10, "Assign", 13), Land(14, "Assign", 11), Land(10, "Assign", 15), Land(17, "Declare", 9), Land(21, "Condition", 8), Land(9, "Assign", 11), Land(10, "Assign", 13), Land(19, "Assign", 11)),
        // The second note of Watch 2 is on the check `1 < 1: false` (hit 6, step 22): the spec said hit 5, the first check of row 1.
        listOf(Land(1, "Declare", 3), Land(2, "Declare", 4), Land(6, "Print", 6), Land(26, "Print", 6), Land(1, "Declare", 3), Land(22, "Condition", 5), Land(1, "Declare", 3), Land(22, "Assign", 6), Land(52, "Print", 9)),
        listOf(Land(2, "Declare", 6), Land(10, "Assign", 9), Land(31, "Print", 12), Land(7, "Assign", 8), Land(8, "Assign", 9), Land(16, "Assign", 9), Land(10, "Assign", 9), Land(13, "Assign", 9), Land(47, "Assign", 9)),
        listOf(Land(2, "Declare", 6), Land(5, "Assign", 8), Land(17, "Assign", 10), Land(5, "Assign", 8), Land(17, "Assign", 10), Land(5, "Declare", 6), Land(13, "Declare", 6)),
    )

    private val replayLandings = listOf(
        // Day 93 p1: 1 (the first look), 7 and 2 (the third look); p2: 2 and 3.
        listOf(Land(6, "Declare", 8), Land(16, "Declare", 8), Land(16, "Declare", 8), Land(19, "Assign", 11), Land(9, "Assign", 11)),
        listOf(Land(2, "Print", 4), Land(2, "Print", 4), Land(5, "Assign", 6), Land(11, "Assign", 6)),
        listOf(Land(17, "Assign", 7), Land(30, "Assign", 7), Land(5, "Assign", 6), Land(11, "Assign", 6)),
        listOf(Land(14, "Assign", 6), Land(14, "Assign", 6), Land(12, "Declare", 5), Land(12, "Declare", 5)),
    )

    private val predictAnswers = listOf(listOf("3", "1"), listOf("9 3 1", "12"), listOf("3 6", "13"), listOf("9 8", "30 40 10"))

    private val traceCells = listOf(
        listOf(listOf("4", "6", "3"), listOf("4", "4", "5"), listOf("4", "3", "4")),
        listOf(listOf("0", "0", "2"), listOf("0", "1", "5"), listOf("1", "0", "9"), listOf("2", "0", "10"), listOf("2", "1", "15")),
        listOf(listOf("0", "0", "19"), listOf("0", "1", "22"), listOf("1", "0", "43"), listOf("1", "1", "50")),
        listOf(listOf("0", "3"), listOf("1", "4"), listOf("2", "0"), listOf("3", "1"), listOf("4", "2")),
    )

    /** What the fixed code prints, and what the planted bug prints (null: the same; a crash message in brackets). */
    private val fixOutputs = listOf(
        listOf("2" to "-1", "1" to null, "0" to "-1", "-1" to null),
        listOf("3 7" to "3 10", "5" to null, "3 2 3" to "3 5 8"),
        listOf("1 4\n2 5\n3 6" to "", "1 3\n2 4" to null, "7\n8\n9" to ""),
        listOf("4 1 2 3" to "4 1 1 1", "5" to null, "9 7" to null, "2 3 1" to "2 3 3"),
    )

    private val writeOutputs = listOf(
        listOf("2", "0", "4", "1", "0", "4"),
        listOf("5 7 9", "4 8", "6", "7 4", "16 27 38 49"),
        listOf("true", "false", "true", "true", "false", "true"),
        listOf("4 5 1 2 3", "1 2 3 4 5", "1 2 3 4 5", "4 5 1 2 3", "9", "40 10 20 30", "3 4 5 6 1 2"),
    )

    private val mutantFails = listOf(
        mapOf("first-above" to listOf("t4", "t6"), "none-is-minus-1" to listOf("t3", "t5"), "misses-last" to listOf("t2", "t4"), "goes-right" to listOf("t1", "t2", "t4", "t6")),
        mapOf("sum-not-reset" to listOf("t1", "t2", "t4", "t5"), "skips-last-row" to listOf("t1", "t2", "t3", "t4", "t5"), "first-row-only" to listOf("t1", "t3", "t4", "t5"), "all-in-box-0" to listOf("t1", "t2", "t4", "t5")),
        mapOf("early-true" to listOf("t2", "t5"), "first-row-only" to listOf("t5"), "swapped-answers" to listOf("t1", "t2", "t3", "t4", "t5", "t6"), "diagonal-only" to listOf("t1", "t4")),
        mapOf("left" to listOf("t1", "t4", "t6", "t7"), "prints-a" to listOf("t1", "t4", "t6", "t7"), "one-place" to listOf("t1", "t2", "t3", "t4", "t7"), "into-a" to listOf("t1", "t2", "t3", "t4", "t5", "t6", "t7")),
    )

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Binary search", "2D arrays", "Matrix operations", "Stage 6 finale: rotate an array by k"), days.map { it.title })
        assertEquals((93..96).toList(), days.map { it.day })
        assertEquals(listOf(6), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s06-l08" to "p2", "java-s02-l14" to "p2", "java-s06-l12" to "p2", "java-s06-l10" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(25, 25, 30, 30), days.map { it.minutes })
        assertEquals(List(4) { 3 }, days.map { it.watch.size })
        assertEquals(List(4) { 2 }, days.map { it.predict.size })
        assertEquals(List(4) { 1 }, days.map { it.trace.size })
        assertEquals(listOf(4, 3, 3, 4), days.map { it.fix.tests.size })
        assertEquals(listOf(6, 5, 6, 7), days.map { it.write.tests.size })
        assertEquals(List(4) { 4 }, days.map { it.write.mutants.size })
        assertEquals(List(4) { "functions" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(3) { "functions" } + "file", days.map { it.write.mode.name.lowercase() })
    }

    /** Exactly one Predict item of each lesson is marked as a later lesson's warm-up. */
    @Test
    fun theWarmUpItemsOfLaterLessonsAreMarked() {
        assertEquals(listOf("p2", "p2", "p2", "p1"), days.map { l -> l.predict.single { it.warmupOk }.id })
        // Day 95's warm-up is Day 94's `p2`, Day 96's is Day 92's `p2`, Day 93's is Day 90's `p2`: all marked in their lessons.
        assertEquals(true, TestLessons.lesson("java-s06-l12").predict.single { it.id == "p2" }.warmupOk)
        assertEquals(true, TestLessons.lesson("java-s06-l10").predict.single { it.id == "p2" }.warmupOk)
        assertEquals(true, TestLessons.lesson("java-s06-l08").predict.single { it.id == "p2" }.warmupOk)
    }

    @Test
    fun theLearnListHoldsDays83To96InOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s06" }
        assertEquals("s06", stage.id)
        assertEquals((1..14).map { "java-s06-l%02d".format(it) }, stage.lessons)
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
                assertEquals("${lesson.id} $id: an import exactly when Arrays is used", program.code.any { "Arrays." in it }, first == "import java.util.Arrays;")
                assertTrue("${lesson.id} $id: boxes", viz.any { it is VizSpec.IndexedBoxes })
            }
            assertTrue("${lesson.id}: the Fix shows the boxes and the frames", lesson.fix.viz.any { it is VizSpec.IndexedBoxes } && VizSpec.StackFrames in lesson.fix.viz)
            assertTrue("${lesson.id}: the Write shows the boxes", lesson.write.viz.any { it is VizSpec.IndexedBoxes })
            // functions mode has no import line: no Fix code, solution or driver uses Arrays.
            val code = lesson.fix.code + lesson.fix.fixed + lesson.write.solution + lesson.fix.tests.flatMap { it.driver } + lesson.write.tests.flatMap { it.driver }
            assertTrue("${lesson.id}: no Arrays in functions mode", code.none { "Arrays" in it })
        }
        // Frames on the three functions-mode Writes, not on Day 96's whole program.
        assertEquals(listOf(true, true, true, false), days.map { VizSpec.StackFrames in it.write.viz })
    }

    @Test
    fun noWatchPredictOrTraceProgramHasAMethodBesidesMainOrShowsFrames() {
        for (lesson in days) for ((id, pv) in programsOf(lesson)) {
            assertFalse("${lesson.id} $id: a method besides main", pv.first.code.any { it.trim().startsWith("static ") })
            assertFalse("${lesson.id} $id: frames", VizSpec.StackFrames in pv.second)
        }
    }

    /** Pointers and counters as the specification lists them. */
    @Test
    fun thePointersAndCountersAreThoseOfTheSpecification() {
        fun grids(viz: List<VizSpec>) = viz.filterIsInstance<VizSpec.CounterGrid>().map { it.outerLine to it.innerLine }
        assertEquals(listOf(4 to 5), grids(days[1].watch[0].viz))
        assertEquals(listOf(4 to 6), grids(days[1].write.viz))
        assertEquals(listOf(3 to 4), grids(days[2].write.viz))
        assertEquals(listOf("r", "c", "k"), (days[2].watch[2].viz.single() as VizSpec.IndexedBoxes).pointers)
        assertEquals(listOf("lo", "mid", "hi"), (days[0].watch[0].viz.single() as VizSpec.IndexedBoxes).pointers)
        assertEquals(listOf("g", "sums"), (days[1].write.viz.filterIsInstance<VizSpec.IndexedBoxes>().single()).vars)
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

    @Test
    fun everyWatchNoteLandsOnTheStepItDescribes() {
        for ((lesson, expected) in days.zip(noteLandings)) {
            val actual = lesson.watch.flatMap { w -> landings(w.notes.map { it.at }, w.program) }
            assertEquals(lesson.id, expected, actual)
        }
    }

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
                assertEquals("${lesson.id} ${item.id}: a one-line answer is typed", InputKind.TEXT, item.input)
                assertFalse("${lesson.id} ${item.id}: no wrong answer is the answer", item.wrong.any { norm(it.answer) == norm(predictAnswer(item, TestLessons.trace(item.program))) })
            }
        }
    }

    /** Day 93's `p1` asks how many times a `Declare` line runs, as the specification says; no other item of these days does. */
    @Test
    fun theOneCountQuestionAsksAboutTheDeclareLine() {
        val ask = days[0].predict.single { it.id == "p1" }.ask
        assertEquals(AskKind.COUNT, ask.kind)
        assertEquals(8, ask.line)
        assertEquals("Declare", ask.event)
        assertEquals(1, days.flatMap { l -> l.predict.map { it.ask.kind } }.count { it == AskKind.COUNT })
    }

    @Test
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        for ((lesson, expected) in days.zip(traceCells)) {
            val item = lesson.trace[0]
            val key = traceTable(item, TestLessons.trace(item.program))
            assertEquals(lesson.id, expected, key.cells.map { row -> row.map { it.trim() } })
            assertTrue("${lesson.id}: 3 to 12 rows", key.cells.size in 3..12)
        }
    }

    @Test
    fun noWatchOfDays93To96Crashes() {
        for (lesson in days) for (w in lesson.watch) assertEquals("${lesson.id} ${w.id}", "normal", w.program.ends)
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
            assertEquals("${lesson.id}: the tests the planted bug fails", expected.map { it.second == null }, buggy.results.map { it.passed })
            if (i != 2) assertEquals("${lesson.id}: what the planted bug prints", expected.map { norm(it.second ?: it.first) }, buggy.results.map { norm(it.actual) })
            assertTrue("${lesson.id}: the code and the fixed code differ", lesson.fix.code != lesson.fix.fixed)
        }
    }

    /** Day 95's planted bug stops with the JDK's message on tests 1 and 3, and is told as a crash past the end. */
    @Test
    fun day95BugGoesPastTheEndAndIsToldWhichBoxAndHowManyBoxes() {
        val day95 = days[2]
        val buggy = grader.runTests(day95, day95.fix.mode, day95.fix.code, day95.fix.tests, day95.fix.fixed)
        val messages = buggy.results.map { (it.trace?.outcome as? com.javavisual.trace.Outcome.Uncaught)?.let { o -> o.typeName + ": " + o.message } }
        assertEquals(
            listOf("ArrayIndexOutOfBoundsException: Index 2 out of bounds for length 2", null, "ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1"),
            messages,
        )
        val feedback = grader.explain(day95, buggy, emptyList(), day95.fix.fixed, day95.fix.tests)
        assertEquals("crash-index", feedback.misconceptionId)
        println("M33 day 95 crash feedback: ${feedback.headline} | ${feedback.why}")
    }

    // ---- The Write ----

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
                assertEquals("${lesson.id} ${mutant.id}: the tests it fails", expected.getValue(mutant.id), report.results.filter { !it.passed }.map { it.testId })
                val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
                assertEquals("${lesson.id} ${mutant.id}", mutant.why, feedback.why)
                assertEquals("${lesson.id} ${mutant.id}", mutant.id, feedback.misconceptionId)
            }
        }
    }

    /** Two mutants change two lines (Day 94's `sum-not-reset`, Day 95's `swapped-answers`). */
    @Test
    fun twoMutantsChangeTwoLines() {
        assertEquals(listOf("sum-not-reset", "swapped-answers"), days.flatMap { it.write.mutants }.filter { it.also != null }.map { it.id })
    }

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
            for (header in lesson.write.solution.map { it.trim() }.filter { it.startsWith("static ") && it.endsWith("{") }) {
                assertFalse("${lesson.id}: the header $header", header.trimEnd('{').trim() in prompt)
            }
        }
        for (i in 0..1) assertTrue("${days[i].id}: says what it gives back", "gives back" in days[i].write.prompt.joinToString(" "))
        assertTrue("${days[2].id}: says what it answers", "answers true" in days[2].write.prompt.joinToString(" "))
    }

    /** Day 96's Write is a whole program in `file` mode with inputs `a` and `k` declared in `main`. */
    @Test
    fun day96IsAWholeProgramWithTheInputsAAndK() {
        val w = days[3].write
        assertEquals(setOf("a", "k"), w.tests.flatMap { it.inputs.keys }.toSet())
        assertTrue(w.tests.all { it.inputs.keys == setOf("a", "k") })
        assertEquals("public class Main {", w.solution.first())
    }

    /** Each Write that gives back a value has a test whose driver stores it in a variable of its type (the M25 finding). */
    @Test
    fun everyWriteThatGivesBackAValueHasATypedDriverLine() {
        val typed = Regex("""^(int|double|boolean|String|int\[\]) \w+ = \w+\(.*\);$""")
        assertEquals(listOf("int p = place(a, 50);"), days[0].write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) })
        assertTrue(days[1].write.tests.all { t -> t.driver.any { typed.matches(it.trim()) } })
        assertEquals(listOf("boolean s = isSymmetric(g);"), days[2].write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) })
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
    fun aWrongReturnTypeOnDays93To95IsToldTheReturnType() {
        val day93 = rejectedOnTheDriver(days[0], listOf("static boolean place(int[] a, int x) {", "    return a.length > 0;", "}"))
        assertEquals("wrong-return-type", day93.misconceptionId)
        println("M33 day 93 return type: ${day93.why}")
        val day94 = rejectedOnTheDriver(days[1], listOf("static int columnSums(int[][] g) {", "    return g.length;", "}"))
        assertEquals("wrong-return-type", day94.misconceptionId)
        val day95 = rejectedOnTheDriver(days[2], listOf("static int isSymmetric(int[][] g) {", "    return 1;", "}"))
        assertEquals("wrong-return-type", day95.misconceptionId)
        println("M33 day 95 return type: ${day95.why}")
    }

    // ---- Lesson-specific checks ----

    /** Day 93: an empty array gives 0 (no box, so x would go first), and `place` finds the first of three equal values. */
    @Test
    fun day93PlaceOnAnEmptyArrayAndOnRepeatedValues() {
        val day93 = days[0]
        val report = grader.runTests(day93, day93.write.mode, day93.write.solution, day93.write.tests, day93.write.solution)
        assertEquals("0", norm(report.results[4].actual))
        assertEquals("1", norm(report.results[3].actual))
    }

    /** Day 96: k as big as the length, or bigger, needs no extra code: `%` wraps it. */
    @Test
    fun day96KBiggerThanTheLengthIsWrappedByTheRemainder() {
        val day96 = days[3]
        val report = grader.runTests(day96, day96.write.mode, day96.write.solution, day96.write.tests, day96.write.solution)
        assertTrue(report.passed)
        assertEquals(norm(report.results[0].actual), norm(report.results[3].actual))
        assertEquals(norm(report.results[1].actual), norm(report.results[2].actual))
    }
}
