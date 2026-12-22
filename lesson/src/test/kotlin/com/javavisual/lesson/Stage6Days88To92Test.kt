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
 * Days 88 to 92 (M32), written to `docs/curriculum/stage-06.md`. The validator checks the form and the
 * JDK checks every output (V13); this holds what the specification says that no rule reads.
 *
 * M32 recounted P6's step counts on the interpreter's real traces: every count below is the real one
 * (and equals the specification's), and `noteLandings` and `replayLandings` hold the step each note and
 * each replay lands on in the real trace (each was read against the narration of its step). No note,
 * replay or trace row had to move.
 */
class Stage6Days88To92Test {
    private val days = (6..10).map { TestLessons.lesson("java-s06-l%02d".format(it)) }
    private val grader = TestLessons.grader

    /** The step a note or a replay lands on: its index in the trace, its event and its line. */
    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(21, 21, 31), listOf(21, 18), listOf(30)),
        Triple(listOf(7, 6, 19), listOf(30, 24), listOf(24)),
        Triple(listOf(21, 24, 16), listOf(10, 13, 27), listOf(20)),
        Triple(listOf(24, 57, 48), listOf(36, 31), listOf(50)),
        Triple(listOf(51, 50, 14), listOf(32, 27), listOf(38)),
    )

    private val noteLandings = listOf(
        listOf(Land(2, "Declare", 4), Land(5, "Assign", 6), Land(11, "Assign", 6), Land(19, "Print", 8), Land(5, "Assign", 6), Land(19, "Print", 8), Land(19, "Declare", 8), Land(27, "Print", 9)),
        listOf(Land(2, "Declare", 4), Land(3, "Assign", 5), Land(4, "Assign", 6), Land(2, "Assign", 4), Land(3, "Assign", 5), Land(3, "Declare", 7), Land(5, "Declare", 9), Land(16, "Condition", 8), Land(17, "Print", 15)),
        listOf(Land(6, "Condition", 8), Land(9, "Condition", 8), Land(17, "Condition", 7), Land(9, "Condition", 8), Land(20, "Condition", 7), Land(6, "Condition", 8), Land(13, "Condition", 7)),
        listOf(Land(4, "Condition", 7), Land(19, "Assign", 10), Land(21, "Condition", 6), Land(22, "Print", 13), Land(2, "Declare", 6), Land(34, "Assign", 11), Land(55, "Print", 15), Land(43, "Condition", 7), Land(46, "Print", 15)),
        listOf(Land(4, "Declare", 7), Land(18, "Declare", 13), Land(32, "Declare", 13), Land(49, "Print", 17), Land(11, "Assign", 10), Land(48, "Print", 17), Land(2, "Declare", 6), Land(5, "Assign", 9), Land(10, "Condition", 8), Land(11, "Assign", 12)),
    )

    private val replayLandings = listOf(
        listOf(Land(17, "Assign", 6), Land(17, "Assign", 6), Land(5, "Assign", 6), Land(11, "Assign", 6)),
        listOf(Land(19, "Assign", 8), Land(22, "Condition", 6), Land(17, "Declare", 7)),
        listOf(Land(6, "Assign", 10), Land(7, "Condition", 6), Land(6, "Condition", 8), Land(6, "Condition", 8), Land(25, "Condition", 7), Land(9, "Condition", 7)),
        // Day 91 p2: 2 (the third swap), 4 (the third comparison, the last one there is), 6 (the third swap).
        listOf(Land(19, "Assign", 8), Land(7, "Assign", 8), Land(23, "Declare", 7), Land(22, "Condition", 6), Land(23, "Declare", 7)),
        listOf(Land(17, "Assign", 12), Land(17, "Assign", 12), Land(7, "Assign", 5)),
    )

    private val predictAnswers = listOf(
        listOf("3 0", "2 1"),
        listOf("1 4", "3"),
        listOf("0 3", "false 1", "1 2 3 4 6"),
        listOf("3 2 1 4", "3"),
        listOf("1 8 3 5", "1 1 1 1"),
    )

    private val traceCells = listOf(
        listOf(listOf("1", "1"), listOf("3", "1"), listOf("1", "2"), listOf("1", "3"), listOf("0", "1")),
        listOf(listOf("1", "4", "10"), listOf("2", "3", "20"), listOf("3", "2", "30")),
        listOf(listOf("0", "4", "12"), listOf("0", "3", "8"), listOf("1", "3", "9")),
        listOf(listOf("0", "0", "4"), listOf("0", "1", "4"), listOf("0", "2", "4"), listOf("1", "1", "3"), listOf("2", "0", "2")),
        listOf(listOf("1", "2", "-1"), listOf("2", "5", "0"), listOf("3", "1", "-1")),
    )

    private val fixOutputs = listOf(
        listOf("2 1 1\n" to "", "0 2 0\n" to "0 0 2\n", "0 0 0\n" to null),
        listOf("3 2 1\n" to "3 2 3\n", "7\n" to null, "9 4\n" to "9 9\n"),
        listOf("true\n" to "false\n", "true\n" to null, "true\n" to "false\n", "false\n" to null),
        listOf("1 2 3 4\n" to "2 1 3 4\n", "1 2 3\n" to null, "1 2\n" to "2 1\n"),
        listOf("1 2 3\n" to "3 1 2\n", "1 2\n" to null, "1 2 3 4\n" to "2 1 3 4\n"),
    )

    private val writeOutputs = listOf(
        listOf("1:\n2: *\n3:\n4: **\n5: *\n", "1:\n2:\n3:\n4:\n5:\n", "1: ***\n2:\n3:\n4:\n5:\n", "1:\n2:\n3:\n4:\n5: *\n", "1: *\n2: *\n3: ***\n4:\n5: *\n"),
        listOf("1 5 4 3 2 6\n", "6 5 4 3 2 1\n", "1 2 3 4 5 6\n", "2 1 3 4 5 6\n", "9 6 7 8 5\n", "3 1 4 5 1\n"),
        listOf("2\n", "0\n", "0\n", "3\n", "1\n", "2\n"),
        listOf("2: 1 2 3\n", "0: 1 2 3\n", "0: 7\n", "6: 1 2 3 4\n", "2: 1 2 2\n", "4: 1 2 4 5 8\n"),
        listOf("1 4 5 9\n", "0 1 4 9\n", "1 4 9 12\n", "7\n", "2 6 6 6\n", "-5 -1 2 3 8\n"),
    )

    private val mutantFails = listOf(
        mapOf("stars-for-m" to listOf("t1", "t2", "t3", "t4", "t5"), "no-line-break" to listOf("t1", "t2", "t3", "t4", "t5"), "box-shift" to listOf("t1", "t3", "t4", "t5"), "one-short" to listOf("t1", "t2", "t3", "t4", "t5")),
        mapOf("whole-array-end" to listOf("t1", "t3", "t4", "t5"), "starts-at-0" to listOf("t1", "t3", "t5", "t6"), "hi-stays" to listOf("t1", "t2", "t5"), "lost-value" to listOf("t1", "t2", "t4", "t5", "t6")),
        mapOf("moves-larger" to listOf("t1", "t5", "t6"), "else-moves-i" to listOf("t1", "t5", "t6"), "j-starts-at-1" to listOf("t1", "t4"), "found-only" to listOf("t1", "t4", "t6")),
        mapOf("swaps-equal" to listOf("t5"), "counts-checks" to listOf("t1", "t2", "t5", "t6"), "one-pass-short" to listOf("t4", "t5"), "largest-first" to listOf("t1", "t2", "t4", "t5", "t6")),
        mapOf("copies-short" to listOf("t1", "t2", "t3", "t5", "t6"), "wrong-comparison" to listOf("t1", "t2", "t3", "t6"), "x-at-end" to listOf("t1", "t2", "t6"), "stops-before-0" to listOf("t2")),
    )

    // ---- The lessons ----

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(
            listOf("Counting with an array", "Reversing in place", "Two pointers on sorted data", "Bubble sort", "Selection sort and insertion sort"),
            days.map { it.title },
        )
        assertEquals((88..92).toList(), days.map { it.day })
        assertEquals(listOf(6), days.map { it.stage }.distinct())
        assertEquals(
            listOf("java-s02-l08" to "p2", "java-s06-l04" to "p2", "java-s06-l05" to "p3", "java-s06-l07" to "p2", "java-s06-l09" to "p2"),
            days.map { d -> d.warmup!!.let { it.lesson to it.item } },
        )
        assertEquals(listOf(25, 25, 25, 25, 30), days.map { it.minutes })
        assertEquals(List(5) { 3 }, days.map { it.watch.size })
        assertEquals(listOf(2, 2, 3, 2, 2), days.map { it.predict.size })
        assertEquals(List(5) { 1 }, days.map { it.trace.size })
        assertEquals(listOf(3, 3, 4, 3, 3), days.map { it.fix.tests.size })
        assertEquals(listOf(5, 6, 6, 6, 6), days.map { it.write.tests.size })
        assertEquals(List(5) { 4 }, days.map { it.write.mutants.size })
        assertEquals(List(5) { "functions" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(5) { "functions" }, days.map { it.write.mode.name.lowercase() })
    }

    /** Each lesson marks the Predict item that a later lesson uses as its warm-up (Days 89, 90 and 91 and 92's items, and Day 88's `p1` for later). */
    @Test
    fun theWarmUpItemsOfLaterLessonsAreMarked() {
        // Day 89 also marks `p1` since M35 (Day 101's warm-up), so it ends with two marked items.
        assertEquals(listOf(listOf("p1"), listOf("p1", "p2"), listOf("p2"), listOf("p2"), listOf("p2")), days.map { l -> l.predict.filter { it.warmupOk }.map { it.id } })
        // Days 88's and 94's sources are Stage 2 items that are marked in their own lessons.
        assertEquals(true, TestLessons.lesson("java-s02-l08").predict.single { it.id == "p2" }.warmupOk)
        assertEquals(true, TestLessons.lesson("java-s02-l14").predict.single { it.id == "p2" }.warmupOk)
    }

    @Test
    fun theLearnListHoldsDays83To92InOrder() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s06" }
        assertEquals("s06", stage.id)
        assertEquals((1..14).map { "java-s06-l%02d".format(it) }, stage.lessons)
        assertEquals((1..143).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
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
            assertTrue("${lesson.id}: the Write shows the boxes and the frames", lesson.write.viz.any { it is VizSpec.IndexedBoxes } && VizSpec.StackFrames in lesson.write.viz)
            // functions mode has no import line: no Fix code, solution or driver uses Arrays.
            val code = lesson.fix.code + lesson.fix.fixed + lesson.write.solution + lesson.fix.tests.flatMap { it.driver } + lesson.write.tests.flatMap { it.driver }
            assertTrue("${lesson.id}: no Arrays in functions mode", code.none { "Arrays" in it })
        }
    }

    /** No Watch, Predict or Trace program of Days 88 to 92 has a method besides `main`, so none shows the stack frames. */
    @Test
    fun noWatchPredictOrTraceProgramHasAMethodBesidesMainOrShowsFrames() {
        for (lesson in days) for ((id, pv) in programsOf(lesson)) {
            assertFalse("${lesson.id} $id: a method besides main", pv.first.code.any { it.trim().startsWith("static ") })
            assertFalse("${lesson.id} $id: frames", VizSpec.StackFrames in pv.second)
        }
    }

    /** Counters on the nested loops (Days 88 to 92), as the specification lists them. */
    @Test
    fun theCounterGridsAreOnTheNestedLoopsOfTheSpecification() {
        fun grids(viz: List<VizSpec>) = viz.filterIsInstance<VizSpec.CounterGrid>().map { it.outerLine to it.innerLine }
        assertEquals(listOf(7 to 9), grids(days[0].write.viz))
        assertEquals(listOf(6 to 7), grids(days[3].watch[1].viz))
        assertEquals(listOf(6 to 7), grids(days[3].watch[2].viz))
        assertEquals(listOf(3 to 4), grids(days[3].fix.viz))
        assertEquals(listOf(4 to 5), grids(days[3].write.viz))
        assertEquals(listOf(6 to 8), grids(days[4].watch[0].viz))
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

    /** Where each Watch note lands, in the real trace. Every one was read against its text (M32). */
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
                assertEquals("${lesson.id} ${item.id}: a one-line answer is typed", InputKind.TEXT, item.input)
                assertFalse("${lesson.id} ${item.id}: no wrong answer is the answer", item.wrong.any { norm(it.answer) == norm(predictAnswer(item, TestLessons.trace(item.program))) })
            }
        }
    }

    /** Day 89's `p2` and Day 91's `p2` ask how many times a `Declare` line runs, as the specification says. */
    @Test
    fun theTwoCountQuestionsAskAboutTheDeclareLines() {
        for ((lesson, item) in listOf(days[1] to "p2", days[3] to "p2")) {
            val ask = lesson.predict.single { it.id == item }.ask
            assertEquals(AskKind.COUNT, ask.kind)
            assertEquals(7, ask.line)
            assertEquals("Declare", ask.event)
        }
        assertEquals(days.flatMap { l -> l.predict.map { it.ask.kind } }.count { it == AskKind.COUNT }, 2)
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

    /** No Watch of these five lessons crashes (Day 87's Watch 3 was the stage's one). */
    @Test
    fun noWatchOfDays88To92Crashes() {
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
            assertEquals("${lesson.id}: what the planted bug prints", expected.map { norm(it.second ?: it.first) }, buggy.results.map { norm(it.actual) })
            assertEquals("${lesson.id}: the tests the planted bug fails", expected.map { it.second == null }, buggy.results.map { it.passed })
            assertTrue("${lesson.id}: the code and the fixed code differ in one or two lines", lesson.fix.code != lesson.fix.fixed)
        }
    }

    /** Day 88's planted bug goes past the end on the first test, with the JDK's message, and is told as a crash past the end. */
    @Test
    fun day88BugGoesPastTheEndAndIsToldWhichBoxAndHowManyBoxes() {
        val day88 = days[0]
        val buggy = grader.runTests(day88, day88.fix.mode, day88.fix.code, day88.fix.tests, day88.fix.fixed)
        val outcome = buggy.results[0].trace?.outcome as com.javavisual.trace.Outcome.Uncaught
        assertEquals("ArrayIndexOutOfBoundsException", outcome.typeName)
        assertEquals("Index 3 out of bounds for length 3", outcome.message)
        assertTrue("the others do not stop", buggy.results.drop(1).all { it.trace?.outcome !is com.javavisual.trace.Outcome.Uncaught })
        val feedback = grader.explain(day88, buggy, emptyList(), day88.fix.fixed, day88.fix.tests)
        assertEquals("crash-index", feedback.misconceptionId)
        println("M32 day 88 crash feedback: ${feedback.headline} | ${feedback.why}")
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

    /** Day 91's `counts-checks` is the stage's one two-line mutant of these days: both of its edits are on different lines. */
    @Test
    fun day91CountsChecksChangesTwoLines() {
        val m = days[3].write.mutants.single { it.id == "counts-checks" }
        assertEquals(9, m.line)
        assertEquals(10, m.also!!.line)
        assertTrue(days.flatMap { it.write.mutants }.count { it.also != null } == 1)
    }

    /** No Write prompt in this stage shows a method signature (M26 to M33). */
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
        assertTrue(days[0].write.prompt.joinToString(" ").contains("prints"))
        assertTrue(days[1].write.prompt.joinToString(" ").contains("reverses"))
        for (i in 2..4) assertTrue("${days[i].id}: says what it gives back", "gives" in days[i].write.prompt.joinToString(" ") || "gives back" in days[i].write.prompt.joinToString(" "))
    }

    /** Each Write that gives back a value has a test whose driver stores it in a variable of its type (the M25 finding). */
    @Test
    fun everyWriteThatGivesBackAValueHasATypedDriverLine() {
        val typed = Regex("""^(int|double|boolean|String|int\[\]) \w+ = \w+\(.*\);$""")
        // Day 88 and Day 89 print and give nothing back. Day 91 and Day 92 type every test; Day 90's last test is typed (changed in M32).
        for (i in 2..4) assertTrue("${days[i].id}: a test with a typed variable", days[i].write.tests.any { t -> t.driver.any { typed.matches(it.trim()) } })
        assertTrue(days[3].write.tests.all { t -> t.driver.any { typed.matches(it.trim()) } })
        assertTrue(days[4].write.tests.all { t -> typed.matches(t.driver.first().trim()) })
        assertEquals(listOf("int c = common(a, b);"), days[2].write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) })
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
    fun aWrongReturnTypeOnDays90To92IsToldTheReturnType() {
        // Day 90: a boolean where a count is needed.
        val day90 = rejectedOnTheDriver(
            days[2],
            listOf("static boolean common(int[] a, int[] b) {", "    return a.length > 0 && b.length > 0;", "}"),
        )
        assertEquals("wrong-return-type", day90.misconceptionId)
        println("M32 day 90 return type: ${day90.why}")
        // Day 91: a void method where the swaps are counted: told that it must give a value back (not a wrong type).
        val day91 = rejectedOnTheDriver(days[3], listOf("static void swaps(int[] a) {", "    a[0] = a[0];", "}"))
        assertEquals("prints-instead-of-returns", day91.misconceptionId)
        // Day 92: an int where a new array is needed.
        val day92 = rejectedOnTheDriver(days[4], listOf("static int insert(int[] a, int x) {", "    return a.length;", "}"))
        assertEquals("wrong-return-type", day92.misconceptionId)
        println("M32 day 92 return type: ${day92.why}")
    }

    // ---- Lesson-specific checks ----

    /** Day 89: the method changes the caller's array. A method that reverses a copy leaves the caller's array as it was. */
    @Test
    fun day89AMethodThatReversesACopyLeavesTheCallersArrayAlone() {
        val day89 = days[1]
        val copying = listOf(
            "static void reversePart(int[] a, int from, int to) {",
            "    int[] b = new int[a.length];",
            "    for (int i = 0; i < a.length; i++) {",
            "        b[i] = a[i];",
            "    }",
            "    int lo = from;",
            "    int hi = to;",
            "    while (lo < hi) {",
            "        int t = b[lo];",
            "        b[lo] = b[hi];",
            "        b[hi] = t;",
            "        lo++;",
            "        hi--;",
            "    }",
            "}",
        )
        val report = grader.runTests(day89, day89.write.mode, copying, day89.write.tests, day89.write.solution)
        assertTrue(report.rejected.isEmpty())
        // Only the test that changes nothing (one box) passes.
        assertEquals(listOf("t1", "t2", "t4", "t5", "t6"), report.results.filter { !it.passed }.map { it.testId })
    }

    /** Day 91: `swaps` also sorts the caller's array, and counts nothing for sorted data. */
    @Test
    fun day91TheSolutionCountsSwapsAndSortsTheCallersArray() {
        val day91 = days[3]
        val report = grader.runTests(day91, day91.write.mode, day91.write.solution, day91.write.tests, day91.write.solution)
        assertTrue(report.passed)
        assertEquals("0: 1 2 3", norm(report.results[1].actual))
        assertEquals("6: 1 2 3 4", norm(report.results[3].actual))
    }

    /** Day 92: an empty array gives an array of one box. */
    @Test
    fun day92InsertIntoAnEmptyArrayGivesOneBox() {
        val day92 = days[4]
        val report = grader.runTests(day92, day92.write.mode, day92.write.solution, day92.write.tests, day92.write.solution)
        assertTrue(report.passed)
        assertEquals("7", norm(report.results[3].actual))
    }
}
