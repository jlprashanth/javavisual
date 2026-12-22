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
 * Days 117 to 120 (M42), written to `docs/curriculum/stage-08.md`. The validator checks the form and the JDK checks every
 * output (V13); this holds what the specification says that no rule reads.
 *
 * M42 recounted P8's step counts on the interpreter's real traces: all 12 Watch, 8 Predict and 4 Trace programs (4 + 2 + 1 for Day 118's
 * and Day 120's shapes included) take exactly the specification's number of steps, and every note, replay and trace row lands on the
 * step the specification means, so none had to move. `noteLandings` and `replayLandings` hold the step each lands on in the real trace.
 */
class Stage8Days117To120Test {
    private val days = (11..14).map { TestLessons.lesson("java-s08-l%02d".format(it)) }
    private val grader = TestLessons.grader

    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(
        Triple(listOf(12, 24, 14), listOf(19, 25), listOf(35)),
        Triple(listOf(10, 20, 16, 11), listOf(25, 14), listOf(40)),
        Triple(listOf(33, 35, 31), listOf(14, 44), listOf(28)),
        Triple(listOf(39, 46), listOf(33, 15), listOf(37)))
    private val noteLandings = listOf(
        listOf(Land(1, "New", 3), Land(6, "Call", 11), Land(7, "Call", 24), Land(16, "Call", 13), Land(17, "Call", 33), Land(3, "Call", 11), Land(11, "Return", 18), Land(9, "Call", 28)),
        listOf(Land(1, "New", 3), Land(6, "Call", 19), Land(7, "Return", 20), Land(1, "New", 3), Land(14, "Call", 27), Land(5, "Call", 13), Land(10, "Call", 29), Land(3, "Declare", 4), Land(4, "Declare", 5), Land(9, "Print", 6)),
        listOf(Land(2, "Assign", 19), Land(9, "Assign", 23), Land(24, "Assign", 30), Land(25, "Assign", 29), Land(10, "Assign", 25), Land(21, "Assign", 7), Land(26, "Assign", 32), Land(16, "Assign", 6), Land(17, "Assign", 7), Land(27, "Condition", 30)),
        listOf(Land(5, "New", 6), Land(18, "New", 8), Land(22, "Declare", 10), Land(12, "Return", 23), Land(26, "Return", 23)))
    private val replayLandings = listOf(
        listOf(Land(10, "Return", 13), Land(13, "Return", 27), Land(18, "Return", 19), Land(22, "Return", 19)),
        listOf(Land(14, "Return", 24), Land(20, "Assign", 6), Land(9, "Return", 21), Land(9, "Return", 21)),
        listOf(Land(9, "Assign", 15), Land(10, "Assign", 16), Land(26, "Assign", 25), Land(38, "Assign", 31)),
        listOf(Land(16, "New", 8), Land(19, "Return", 30), Land(8, "Return", 13), Land(12, "Return", 13)))
    private val predictAnswers = listOf(listOf("hoohoo ququ", "14 2"), listOf("10", "6 9"), listOf("2 cup null", "3 10"), listOf("7", "120 140"))
    private val traceCells = listOf(
        listOf(listOf("0", "2", "2"), listOf("1", "5", "7"), listOf("2", "5", "12"), listOf("3", "2", "14")),
        listOf(listOf("0", "55", "55"), listOf("1", "22", "77"), listOf("2", "55", "132")),
        listOf(listOf("0", "9"), listOf("1", "11"), listOf("2", "11")),
        listOf(listOf("0", "16", "16"), listOf("1", "10", "26"), listOf("2", "10", "36")))
    /** What each Fix test prints with the fixed code, and with the planted bug (null: the same; "": the run stops with an exception). */
    private val fixOutputs = listOf(
        listOf("size 3, area 9" to null, "size 4, area 8" to "size 4, area 16", "size 3, area 4" to "size 3, area 9"),
        listOf("true" to "false", "false" to null, "true false" to "false false"),
        listOf("Bo" to "", "Ann" to "", "Bo" to null),
        listOf("12" to "7", "4" to null, "0" to "2"))
    private val writeOutputs = listOf(
        listOf("13", "7", "3", "23", "8 5"),
        listOf("7", "5", "8", "2", "15", "10"),
        listOf("8", "0", "7", "15", "55", "3 10"),
        listOf("6\n2\n6\ntotal 14", "total 0", "1\n1\n1\ntotal 3", "0\ntotal 0", "4\n12\ntotal 16"))
    private val mutantFails = listOf(
        mapOf("no-card" to listOf("t1", "t2", "t3", "t4", "t5"), "card-each-day" to listOf("t1", "t2", "t3", "t4", "t5"), "kid-at-5" to listOf("t2", "t4", "t5"), "prices-swapped" to listOf("t1", "t2", "t4", "t5")),
        mapOf("plus-inside" to listOf("t1", "t2", "t3", "t5", "t6"), "no-base" to listOf("t1", "t2", "t3", "t5", "t6"), "rounded-up" to listOf("t1", "t2", "t6"), "pen-free" to listOf("t4", "t6")),
        mapOf("count-not-moved" to listOf("t1", "t3", "t4", "t5", "t6"), "starts-at-1" to listOf("t1", "t3", "t4", "t5", "t6"), "price-of-first" to listOf("t1", "t4", "t5", "t6"), "sum-not-added" to listOf("t1", "t4", "t5", "t6")),
        mapOf("rates-swapped" to listOf("t1", "t3", "t5"), "total-not-added" to listOf("t1", "t3", "t5"), "fee-not-hours" to listOf("t1", "t4", "t5"), "plus-not-times" to listOf("t1", "t3", "t4", "t5")))

    private fun programsOf(l: Lesson) = l.watch.map { it.id to (it.program to it.viz) } + l.predict.map { it.id to (it.program to it.viz) } + l.trace.map { it.id to (it.program to it.viz) }

    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd(Char(10))

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Abstract classes", "Interfaces", "Objects working together", "Stage 8 finale: a small model"), days.map { it.title })
        assertEquals((117..120).toList(), days.map { it.day })
        assertEquals(listOf(8), days.map { it.stage }.distinct())
        assertEquals(listOf("java-s08-l09" to "p1", "java-s08-l11" to "p1", "java-s08-l12" to "p1", "java-s08-l13" to "p1"), days.map { d -> d.warmup!!.let { it.lesson to it.item } })
        assertEquals(listOf(25, 25, 25, 30), days.map { it.minutes })
        assertEquals(listOf(3, 4, 3, 2), days.map { it.watch.size })
        assertEquals(List(4) { 2 }, days.map { it.predict.size })
        assertEquals(List(4) { 1 }, days.map { it.trace.size })
        assertEquals(List(4) { 3 }, days.map { it.fix.tests.size })
        assertEquals(listOf(5, 6, 6, 5), days.map { it.write.tests.size })
        assertEquals(List(4) { 4 }, days.map { it.write.mutants.size })
        assertEquals(List(4) { "types" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(listOf("types", "types", "types", "file"), days.map { it.write.mode.name.lowercase() })
    }

    /** Each lesson marks one item, and each is the item the next lessons use as a warm-up; no earlier item needed marking this time. */
    @Test
    fun theWarmUpItemsAreMarked() {
        // Day 119 also marks p2: Day 121 (M46) takes it as its warm-up (stage-09.md, "Warm-ups").
        assertEquals(listOf(listOf("p1"), listOf("p1"), listOf("p1", "p2"), listOf("p1")), days.map { l -> l.predict.filter { it.warmupOk }.map { it.id } })
        for ((lesson, item) in days.map { d -> d.warmup!!.let { it.lesson to it.item } }) {
            assertTrue("$lesson $item", TestLessons.lesson(lesson).predict.single { it.id == item }.warmupOk)
        }
    }

    @Test
    fun theLearnListHoldsDays117To120AtTheEndOfStageEight() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s08" }
        assertEquals((1..14).map { "java-s08-l%02d".format(it) }, stage.lessons)
        assertEquals(course.stages[course.stages.size - 4], stage)
        assertEquals((1..143).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyProgramIsAWholeFileWithTheHeapGraph() {
        for (lesson in days) {
            for ((id, pv) in programsOf(lesson)) {
                val (program, viz) = pv
                assertEquals(ProgramFrame.FILE, program.frame)
                assertEquals("${lesson.id} $id", "public class Main {", program.code.first())
                // Day 117 `p1` and Day 120 `p2` name `stackFrames` only (the stage's rule says the heap graph on every program); the entry is followed.
                if ((lesson.id to id) !in listOf("java-s08-l11" to "p1", "java-s08-l14" to "p2")) assertTrue("${lesson.id} $id: the heap graph", viz.any { it is VizSpec.HeapGraph })
                assertTrue("${lesson.id} $id: no line over 80 characters", program.code.all { it.length <= 80 })
            }
            assertTrue("${lesson.id}: the Fix shows the frames and the heap", VizSpec.StackFrames in lesson.fix.viz && lesson.fix.viz.any { it is VizSpec.HeapGraph })
            assertTrue("${lesson.id}: the Write shows the frames and the heap", VizSpec.StackFrames in lesson.write.viz && lesson.write.viz.any { it is VizSpec.HeapGraph })
        }
        // Day 120's Trace also shows the rounds of its loop.
        assertTrue(days[3].trace[0].viz.any { it is VizSpec.IterationTable })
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

    /** No Watch, Predict or Trace program of these four lessons crashes. */
    @Test
    fun noProgramOfTheFourLessonsCrashes() {
        for (lesson in days) for ((id, pv) in programsOf(lesson)) {
            assertEquals("${lesson.id} $id", "normal", (pv.first.ends))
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
        // Day 119's planted bug stops with NullPointerException on Fix tests 1 and 2 (the loop reads a null box).
        val fix = days[2].fix
        val buggy = grader.runTests(days[2], fix.mode, fix.code, fix.tests, fix.fixed)
        assertFalse(buggy.results[0].passed)
        assertFalse(buggy.results[1].passed)
        assertTrue(buggy.results[2].passed)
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

    /** Day 117's `prices-swapped` and Day 120's `rates-swapped` are the mutants of these lessons that edit two lines. */
    @Test
    fun theTwoLineMutantsAreTheOnesTheSpecificationNames() {
        assertEquals(listOf("java-s08-l11 prices-swapped", "java-s08-l14 rates-swapped"), days.flatMap { l -> l.write.mutants.filter { it.also != null }.map { l.id + " " + it.id } })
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
        }
    }

    /**
     * Where a Write's method gives back a number, its tests store it in an `int` variable, so a wrong return type is caught on the
     * driver line (the M25 finding): Day 117 `total`, Day 118 `price`, Day 119 `total`. The specification printed the call directly,
     * which accepts any type; outputs are unchanged. Day 120's Write is a whole program: nothing is called from outside.
     */
    @Test
    fun everyWriteWhoseMethodGivesAValueBackHasATypedDriverLine() {
        val typed = Regex("""^int \w+ = [\w.]+\(.*\);$""")
        for (lesson in days.take(3)) {
            for (test in lesson.write.tests.filter { it.driver.any { l -> l.contains(".total(") || l.contains(".price(") } }.filter { !(lesson.id == "java-s08-l12" && it.id == "t6") }) {
                assertTrue("${lesson.id} ${test.id}: a typed driver line", test.driver.any { typed.matches(it.trim()) })
            }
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
        val day117 = lesson117WithReturnType("String")
        assertEquals("wrong-return-type", rejectedOnTheDriver(days[0], day117).misconceptionId)
    }

    private fun lesson117WithReturnType(type: String): List<String> =
        days[0].write.solution.map { it.replace("    int total(int days) {", "    $type total(int days) {").replace("return 3 + days * perDay();", "return \"\" + (3 + days * perDay());") }

    /** A class that has no method of the name the driver calls is told so (`types` mode). */
    @Test
    fun aMethodTheDriverCallsThatIsMissingIsToldTheName() {
        val lesson = days[2]
        val code = lesson.write.solution.map { it.replace("total", "sum") }
        assertEquals("no-such-method", rejectedOnTheDriver(lesson, code).misconceptionId)
    }
}
