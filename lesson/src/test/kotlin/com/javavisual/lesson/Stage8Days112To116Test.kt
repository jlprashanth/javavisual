package com.javavisual.lesson

import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.Outcome
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Days 112 to 116 (M41), written to `docs/curriculum/stage-08.md`. The validator checks the form and the JDK checks every
 * output (V13); this holds what the specification says that no rule reads.
 *
 * M41 recounted P8's step counts on the interpreter's real traces: all 15 Watch, 10 Predict and 5 Trace programs take exactly the
 * specification's number of steps, and every note, replay and trace row lands on the step the specification means, so none had to move. `noteLandings` and `replayLandings` hold the step
 * each lands on in the real trace.
 */
class Stage8Days112To116Test {
    private val days = (6..10).map { TestLessons.lesson("java-s08-l%02d".format(it)) }
    private val grader = TestLessons.grader

    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(Triple(listOf(14, 18, 14), listOf(55, 21), listOf(48)),
        Triple(listOf(14, 21, 30), listOf(21, 20), listOf(52)),
        Triple(listOf(14, 12, 23), listOf(14, 16), listOf(46)),
        Triple(listOf(11, 11, 9), listOf(11, 11), listOf(39)),
        Triple(listOf(11, 8, 20), listOf(10, 8), listOf(38)))
    private val noteLandings = listOf(listOf(Land(1, "New", 3), Land(8, "Condition", 14), Land(11, "Return", 20), Land(8, "Condition", 21), Land(12, "Assign", 22), Land(4, "Condition", 14), Land(8, "Condition", 14)),
        listOf(Land(7, "Call", 18), Land(8, "Return", 19), Land(10, "Call", 18), Land(7, "New", 4), Land(19, "Print", 7), Land(19, "Call", 20), Land(21, "Declare", 24), Land(22, "Return", 25), Land(27, "Return", 25)),
        listOf(Land(1, "New", 3), Land(3, "Call", 13), Land(11, "Print", 24), Land(2, "Call", 18), Land(5, "Print", 13), Land(7, "Print", 20), Land(16, "Call", 17), Land(6, "Assign", 23), Land(20, "Return", 18)),
        listOf(Land(5, "Call", 10), Land(7, "Call", 17), Land(8, "Return", 18), Land(3, "New", 4), Land(7, "Call", 17), Land(3, "Call", 16), Land(4, "Call", 9), Land(6, "Return", 17)),
        listOf(Land(1, "New", 3), Land(5, "Print", 4), Land(6, "Declare", 5), Land(5, "Print", 4), Land(6, "Throw", 5), Land(6, "Condition", 5), Land(7, "Declare", 6), Land(13, "Condition", 5)))
    private val replayLandings = listOf(listOf(Land(37, "Condition", 15), Land(2, "Assign", 12), Land(8, "Condition", 16), Land(15, "Assign", 17)),
        listOf(Land(14, "Return", 19), Land(12, "Declare", 17), Land(7, "New", 4), Land(17, "Return", 24)),
        listOf(Land(5, "Print", 10), Land(7, "Print", 17), Land(4, "Assign", 12), Land(13, "Return", 26)),
        listOf(Land(5, "Call", 17), Land(8, "Return", 11), Land(7, "Return", 17), Land(3, "Call", 23)),
        listOf(Land(5, "Return", 18), Land(3, "Declare", 4), Land(3, "Declare", 4), Land(4, "Declare", 5)))
    private val predictAnswers = listOf(listOf("10", "70 100"), listOf("3.05 12.40", "false true true"), listOf("ABC", "9 27"), listOf("circle shape", "30"), listOf("2 2 true", "true true false"))
    private val traceCells = listOf(
        listOf(listOf("0", "20"), listOf("1", "45"), listOf("2", "50"), listOf("3", "50")),
        listOf(listOf("0", "false", "false"), listOf("1", "true", "true"), listOf("2", "true", "false")),
        listOf(listOf("1", "7"), listOf("2", "22"), listOf("3", "44"), listOf("4", "74")),
        listOf(listOf("0", "8", "8"), listOf("1", "4", "12"), listOf("2", "8", "20"), listOf("3", "4", "24")),
        listOf(listOf("0", "1", "2"), listOf("1", "1", "6"), listOf("2", "2", "8"), listOf("3", "2", "12")),
    )
    /** What each Fix test prints with the fixed code, and with the planted bug (null: the same; "ClassCastException": the run stops). */
    private val fixOutputs = listOf(
        listOf("70" to null, "100" to "-50", "0" to null),
        listOf("true" to null, "false" to "true", "false" to "true"),
        listOf("Tom says meow" to "null says meow", "Kit" to "null", "Rex" to null),
        listOf("Rex the dog, young" to "Rex, young", "Max the dog" to null, "Bo the dog, young" to "Bo, young"),
        listOf("fetch" to null, "rest" to "", "rest" to null),
    )
    private val writeOutputs = listOf(
        listOf("31", "20", "130", "0", "2", "5 1"),
        listOf("9:05", "7:00", "at 12:30", "true false", "false false", "false"),
        listOf("hat 50", "pen 0", "150 15", "49", "box 30", "40"),
        listOf("260", "160", "100", "200", "60 160"),
        listOf("2x3", "square", "shape", "shape", "5x1"),
    )
    private val mutantFails = listOf(
        mapOf("or-not-and" to listOf("t2", "t4"), "no-top-check" to listOf("t4"), "top-refused" to listOf("t3"), "birthday-past-130" to listOf("t3")),
        mapOf("no-zero" to listOf("t1", "t2"), "hours-only" to listOf("t5"), "or-not-and" to listOf("t5"), "same-object" to listOf("t4")),
        mapOf("divides-first" to listOf("t1", "t3", "t4"), "gives-pays" to listOf("t1", "t2", "t3", "t4", "t6"), "percent-not-set" to listOf("t1", "t3", "t4", "t6"), "wrong-to-super" to listOf("t1", "t3", "t4", "t6")),
        mapOf("bonus-only" to listOf("t1", "t4", "t5"), "other-name" to listOf("t1", "t3", "t4", "t5"), "bonus-in-worker" to listOf("t1", "t2", "t3", "t4", "t5")),
        mapOf("all-square" to listOf("t5"), "height-first" to listOf("t1", "t5"), "w-not-stored" to listOf("t1", "t2", "t5")),
    )

    private fun programsOf(l: Lesson) = l.watch.map { it.id to (it.program to it.viz) } + l.predict.map { it.id to (it.program to it.viz) } + l.trace.map { it.id to (it.program to it.viz) }

    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd(Char(10))

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Encapsulation", "toString and equals", "Inheritance", "Overriding and polymorphism", "Casting objects"), days.map { it.title })
        assertEquals((112..116).toList(), days.map { it.day })
        assertEquals(listOf(8), days.map { it.stage }.distinct())
        assertEquals(listOf("java-s08-l04" to "p2", "java-s07-l02" to "p2", "java-s08-l05" to "p1", "java-s08-l08" to "p1", "java-s08-l07" to "p2"), days.map { d -> d.warmup!!.let { it.lesson to it.item } })
        assertEquals(listOf(25, 30, 25, 25, 25), days.map { it.minutes })
        assertEquals(List(5) { 3 }, days.map { it.watch.size })
        assertEquals(List(5) { 2 }, days.map { it.predict.size })
        assertEquals(List(5) { 1 }, days.map { it.trace.size })
        assertEquals(List(5) { 3 }, days.map { it.fix.tests.size })
        assertEquals(listOf(6, 6, 6, 5, 5), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 3, 3), days.map { it.write.mutants.size })
        assertEquals(List(5) { "types" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(5) { "types" }, days.map { it.write.mode.name.lowercase() })
    }

    /** Each lesson marks one item; the warm-up of Day 113 is Day 98's `p2`, marked by M41 (Day 98 now marks `p1` and `p2`). */
    @Test
    fun theWarmUpItemsAreMarked() {
        assertEquals(listOf("p1", "p2", "p1", "p1", "p2"), days.map { l -> l.predict.single { it.warmupOk }.id })
        for ((lesson, item) in days.map { d -> d.warmup!!.let { it.lesson to it.item } }) {
            assertTrue("$lesson $item", TestLessons.lesson(lesson).predict.single { it.id == item }.warmupOk)
        }
        assertEquals(listOf("p1", "p2"), TestLessons.lesson("java-s07-l02").predict.filter { it.warmupOk }.map { it.id })
    }

    @Test
    fun theLearnListHoldsDays112To116InStageEight() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s08" }
        assertEquals((1..14).map { "java-s08-l%02d".format(it) }, stage.lessons)
        assertEquals((1..138).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyProgramIsAWholeFileWithTheHeapGraph() {
        for (lesson in days) {
            for ((id, pv) in programsOf(lesson)) {
                val (program, viz) = pv
                assertEquals(ProgramFrame.FILE, program.frame)
                assertEquals("${lesson.id} $id", "public class Main {", program.code.first())
                // The entries of Day 114 `p1` and Day 115 `p2` name `stackFrames` only (the stage's rule says the heap graph on every program).
                if ((lesson.id to id) !in listOf("java-s08-l08" to "p1", "java-s08-l09" to "p2")) assertTrue("${lesson.id} $id: the heap graph", viz.any { it is VizSpec.HeapGraph })
                assertTrue("${lesson.id} $id: no line over 80 characters", program.code.all { it.length <= 80 })
            }
            assertTrue("${lesson.id}: the Fix shows the frames and the heap", VizSpec.StackFrames in lesson.fix.viz && lesson.fix.viz.any { it is VizSpec.HeapGraph })
            assertTrue("${lesson.id}: the Write shows the frames and the heap", VizSpec.StackFrames in lesson.write.viz && lesson.write.viz.any { it is VizSpec.HeapGraph })
        }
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
    fun theTraceTablesHoldTheValuesTheirColumnNotesTalkAbout() {
        for ((lesson, expected) in days.zip(traceCells)) {
            val item = lesson.trace[0]
            val key = traceTable(item, TestLessons.trace(item.program))
            assertEquals(lesson.id, expected, key.cells.map { row -> row.map { it.trim() } })
        }
    }

    /** Only Day 116's Watch 2 crashes, and it says so. */
    @Test
    fun onlyDay116Watch2Crashes() {
        for (lesson in days) for (w in lesson.watch) {
            assertEquals("${lesson.id} ${w.id}", if (lesson.id == "java-s08-l10" && w.id == "w2") "crash:ClassCastException" else "normal", w.program.ends)
        }
        val outcome = TestLessons.trace(days[4].watch[1].program).outcome as Outcome.Uncaught
        assertEquals("ClassCastException", outcome.typeName)
        for (lesson in days) for ((id, pv) in programsOf(lesson).filter { it.first.startsWith("p") || it.first.startsWith("t") }) {
            assertTrue("${lesson.id} $id ends normally", TestLessons.trace(pv.first).outcome is Outcome.Normal)
        }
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
            assertEquals(expected.map { norm(it.second ?: it.first) }, buggy.results.map { norm(it.actual) })
        }
        // Day 116's planted bug stops with ClassCastException on Fix test 2 (nothing printed).
        val fix = days[4].fix
        val buggy = grader.runTests(days[4], fix.mode, fix.code, fix.tests, fix.fixed)
        assertFalse(buggy.results[1].passed)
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

    /** The two-line mutant of Day 115 (`other-name`) edits two lines. */
    @Test
    fun theTwoLineMutantsAreTheOnesTheSpecificationNames() {
        assertEquals(listOf("java-s08-l09 other-name"), days.flatMap { l -> l.write.mutants.filter { it.also != null }.map { l.id + " " + it.id } })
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
            for (header in lesson.write.solution.map { it.trim() }.filter { it.endsWith("{") && it.contains("(") && !it.startsWith("if") }) {
                assertFalse("${lesson.id}: the header $header", header.trimEnd('{').trim() in prompt)
            }
        }
    }

    /**
     * Where a Write's method gives back a value that prints the same under another type, one test stores it in a variable of its
     * type, so a wrong return type is caught on the driver line (the M25 finding): Day 112 `int`, Day 114 `int`, Day 115 `int`,
     * Day 116 `String`. Day 113's methods override `Object`'s, so javac fixes their types.
     */
    @Test
    fun everyWriteWhoseMethodGivesAValueBackHasATypedDriverLine() {
        val typed = Regex("""^(String|int) \w+ = [\w.]+\(.*\);$""")
        for ((lesson, expectTyped) in days.zip(listOf(true, false, true, true, true))) {
            val lines = lesson.write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) }
            if (expectTyped) assertTrue("${lesson.id}: a typed driver line", lines.isNotEmpty())
        }
    }

    private fun rejectedOnTheDriver(lesson: Lesson, code: List<String>) = run {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size)
        grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    @Test
    fun aWrongReturnTypeIsToldTheReturnType() {
        val day112 = listOf(
            "class Age {", "    private int years;", "    String getAge() {", "        return \"\" + years;", "    }", "    void setAge(int y) {", "        if (y >= 0 && y <= 130) {", "            years = y;", "        }", "    }",
            "    void birthday() {", "        if (years < 130) {", "            years = years + 1;", "        }", "    }", "}",
        )
        assertEquals("wrong-return-type", rejectedOnTheDriver(days[0], day112).misconceptionId)
        val day115 = listOf(
            "class Worker {", "    int hours;", "    Worker(int hours) {", "        this.hours = hours;", "    }", "    String pay() {", "        return \"\" + hours * 20;", "    }", "}",
            "class Boss extends Worker {", "    Boss(int hours) {", "        super(hours);", "    }", "}",
        )
        assertEquals("wrong-return-type", rejectedOnTheDriver(days[3], day115).misconceptionId)
    }

    /** A class that has no method of the name the driver calls is told so (`types` mode). */
    @Test
    fun aMethodTheDriverCallsThatIsMissingIsToldTheName() {
        val lesson = days[4]
        val code = lesson.write.solution.map { it.replace("kind", "type") }
        assertEquals("no-such-method", rejectedOnTheDriver(lesson, code).misconceptionId)
    }
}
