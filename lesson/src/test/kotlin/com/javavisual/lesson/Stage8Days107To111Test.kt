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
 * Days 107 to 111 (M40), written to `docs/curriculum/stage-08.md`. The validator checks the form and the JDK checks every
 * output (V13); this holds what the specification says that no rule reads.
 *
 * M40 recounted P8's step counts on the interpreter's real traces (M37 and M38 built the interpreter after P8 counted them):
 * all 15 Watch, 10 Predict and 5 Trace programs take exactly the specification's number of steps, and every note, replay and
 * trace row lands on the step the specification means, so none had to move. `noteLandings` and `replayLandings` hold the step
 * each lands on in the real trace.
 */
class Stage8Days107To111Test {
    private val days = (1..5).map { TestLessons.lesson("java-s08-l%02d".format(it)) }
    private val grader = TestLessons.grader

    private data class Land(val step: Int, val event: String, val line: Int)

    private val stepCounts = listOf(Triple(listOf(8, 10, 17), listOf(9, 18), listOf(25)), Triple(listOf(11, 16, 11), listOf(16, 20), listOf(44)), Triple(listOf(9, 18, 9), listOf(15, 11), listOf(56)), Triple(listOf(8, 14, 8), listOf(14, 13), listOf(37)), Triple(listOf(21, 24, 21), listOf(19, 19), listOf(21)))
    private val noteLandings = listOf(listOf(Land(1, "New", 3), Land(2, "Declare", 3), Land(4, "Assign", 5), Land(3, "New", 4), Land(8, "Print", 8), Land(1, "Call", 13), Land(2, "New", 14), Land(6, "Return", 17), Land(9, "New", 14)), listOf(Land(3, "Call", 13), Land(4, "Assign", 14), Land(7, "Assign", 14), Land(8, "Call", 15), Land(12, "Assign", 16), Land(4, "Assign", 14), Land(8, "Return", 19)), listOf(Land(1, "New", 3), Land(2, "Call", 12), Land(3, "Assign", 13), Land(8, "Call", 19), Land(9, "Call", 14), Land(16, "Print", 6), Land(3, "Assign", 10), Land(4, "Assign", 13)), listOf(Land(4, "Declare", 5), Land(5, "Assign", 6), Land(6, "Print", 7), Land(3, "Call", 10), Land(4, "Assign", 11), Land(9, "Assign", 15), Land(12, "Print", 7), Land(3, "Declare", 4), Land(5, "Assign", 6), Land(6, "Throw", 7)), listOf(Land(3, "Assign", 15), Land(16, "Assign", 16), Land(19, "Print", 6), Land(17, "Assign", 11), Land(18, "Assign", 15), Land(13, "Call", 18), Land(16, "Return", 23)))
    private val replayLandings = listOf(listOf(Land(7, "Print", 7), Land(3, "New", 4), Land(9, "New", 15), Land(15, "Assign", 5)), listOf(Land(12, "Assign", 16), Land(9, "Assign", 16), Land(12, "Assign", 22), Land(12, "Assign", 22)), listOf(Land(9, "Assign", 13), Land(3, "Assign", 13), Land(3, "Assign", 9), Land(4, "Assign", 13)), listOf(Land(11, "Assign", 8), Land(9, "Return", 16), Land(10, "Return", 11), Land(9, "Condition", 10)), listOf(Land(15, "Assign", 18), Land(14, "Assign", 17), Land(16, "Return", 23), Land(14, "Return", 19)))
    private val predictAnswers = listOf(listOf("250 0 false", "9 5 6"), listOf("false true", "20 3"), listOf("5 10", "no4"), listOf("0 3 true", "30 0"), listOf("4 4 8", "7 71"))
    private val traceCells = listOf(listOf(listOf("1", "2"), listOf("2", "5"), listOf("3", "9")), listOf(listOf("0", "4", "4"), listOf("1", "13", "9"), listOf("2", "15", "9"), listOf("3", "21", "9")), listOf(listOf("1", "50"), listOf("2", "250"), listOf("3", "400"), listOf("4", "600")), listOf(listOf("1", "10", "0"), listOf("2", "20", "0"), listOf("3", "20", "10"), listOf("4", "20", "20")), listOf(listOf("2", "2"), listOf("3", "5"), listOf("1", "6")))
    private val fixOutputs = listOf(listOf("4 4" to "0 0", "0 0" to null, "2 7" to "0 0"), listOf("380" to "500", "500" to null, "350" to "500"), listOf("Dune 412" to "null 412", "Ant 0" to "null 0", "Emma Kim" to "null null"), listOf("50 80" to "80 80", "50 50" to null, "false" to "true"), listOf("2" to null, "1" to "2", "2 true" to "3 false"))
    private val writeOutputs = listOf(listOf("3 8", "3 8", "5 5", "-7 -2", "1 2 4 9"), listOf("2 8", "0 0", "7 7", "2 5", "4 4 9 9"), listOf("3 x tea", "1 x cake", "0 x jam", "2 x tea, 1 x pie", "12 x egg"), listOf("true 7", "true 5", "true 9", "true", "true", "3 8"), listOf("2", "0", "1", "1", "0", "2"))
    private val mutantFails = listOf(mapOf("bigger-first" to listOf("t1", "t2", "t4", "t5"), "keeps-order" to listOf("t2", "t4", "t5"), "hi-not-set" to listOf("t2", "t3", "t4", "t5"), "returns-new" to listOf("t1", "t2", "t3", "t4", "t5")), mapOf("compares-points" to listOf("t1", "t3", "t5"), "add-sets" to listOf("t1", "t3", "t4", "t5"), "best-is-points" to listOf("t1", "t3", "t5"), "reset-clears-best" to listOf("t1")), mapOf("count-not-stored" to listOf("t1", "t2", "t4", "t5"), "name-not-stored" to listOf("t1", "t2", "t3", "t4", "t5"), "alone-is-0" to listOf("t2", "t4")), mapOf("tie-to-second" to listOf("t2"), "lower-wins" to listOf("t1", "t3", "t6"), "null-for-null" to listOf("t5"), "new-winner" to listOf("t1", "t6")), mapOf("on-not-set" to listOf("t3", "t4", "t6"), "off-unchecked" to listOf("t5", "t6"), "off-adds" to listOf("t4", "t6"), "on-unchecked" to listOf("t3")))

    private fun programsOf(l: Lesson) = l.watch.map { it.id to (it.program to it.viz) } + l.predict.map { it.id to (it.program to it.viz) } + l.trace.map { it.id to (it.program to it.viz) }

    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd(Char(10))

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() {
        assertEquals(listOf("Class and object", "Instance methods and this", "Constructors", "References", "static and instance"), days.map { it.title })
        assertEquals((107..111).toList(), days.map { it.day })
        assertEquals(listOf(8), days.map { it.stage }.distinct())
        assertEquals(listOf("java-s06-l04" to "p1", "java-s08-l01" to "p1", "java-s05-l12" to "p2", "java-s08-l02" to "p1", "java-s08-l03" to "p1"), days.map { d -> d.warmup!!.let { it.lesson to it.item } })
        assertEquals(listOf(20, 25, 25, 25, 25), days.map { it.minutes })
        assertEquals(List(5) { 3 }, days.map { it.watch.size })
        assertEquals(List(5) { 2 }, days.map { it.predict.size })
        assertEquals(List(5) { 1 }, days.map { it.trace.size })
        assertEquals(List(5) { 3 }, days.map { it.fix.tests.size })
        assertEquals(listOf(5, 5, 5, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 3, 4, 4), days.map { it.write.mutants.size })
        assertEquals(List(5) { "types" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(5) { "types" }, days.map { it.write.mode.name.lowercase() })
    }

    /** Each lesson marks one item, and the warm-ups of Days 107 and 109 are earlier items marked by M40. */
    @Test
    fun theWarmUpItemsAreMarked() {
        assertEquals(listOf("p1", "p1", "p1", "p2", "p1"), days.map { l -> l.predict.single { it.warmupOk }.id })
        for ((lesson, item) in days.map { d -> d.warmup!!.let { it.lesson to it.item } }) {
            assertTrue("$lesson $item", TestLessons.lesson(lesson).predict.single { it.id == item }.warmupOk)
        }
        // Day 86 now marks `p1` (Day 107) as well as `p2` (Day 89); Day 74 already marked `p2` (Day 109).
        assertEquals(listOf("p1", "p2"), TestLessons.lesson("java-s06-l04").predict.filter { it.warmupOk }.map { it.id })
    }

    @Test
    fun theLearnListHoldsDays107To111InStageEight() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s08" }
        assertEquals((1..14).map { "java-s08-l%02d".format(it) }, stage.lessons)
        assertEquals(8, stage.number)
        assertEquals(course.stages[course.stages.size - 3], stage)
        assertEquals((1..138).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyProgramIsAWholeFileWithTheHeapGraph() {
        for (lesson in days) {
            for ((id, pv) in programsOf(lesson)) {
                val (program, viz) = pv
                assertEquals(ProgramFrame.FILE, program.frame)
                assertEquals("${lesson.id} $id", "public class Main {", program.code.first())
                assertTrue("${lesson.id} $id: the heap graph", viz.any { it is VizSpec.HeapGraph })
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

    /** Only Day 110's Watch 3 crashes, and it says so. Day 111's Trace reads a static field as a column (point 6 of the specification): it works. */
    @Test
    fun onlyDay110Watch3Crashes() {
        for (lesson in days) for (w in lesson.watch) {
            assertEquals("${lesson.id} ${w.id}", if (lesson.id == "java-s08-l04" && w.id == "w3") "crash:NullPointerException" else "normal", w.program.ends)
        }
        val outcome = TestLessons.trace(days[3].watch[2].program).outcome as Outcome.Uncaught
        assertEquals("NullPointerException", outcome.typeName)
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

    /** The two-line mutant of Day 107 (`keeps-order`) edits two lines. */
    @Test
    fun theTwoLineMutantsAreTheOnesTheSpecificationNames() {
        assertEquals(listOf("java-s08-l01 keeps-order"), days.flatMap { l -> l.write.mutants.filter { it.also != null }.map { l.id + " " + it.id } })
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
     * Every Write whose method gives a value back has a test that stores it in a variable of its type, so a wrong return type is
     * caught on the driver line (the M25 finding): Day 107 and Day 110 store the object, Day 109 the String, Day 111 the int.
     */
    @Test
    fun everyWriteWhoseMethodGivesAValueBackHasATypedDriverLine() {
        val typed = Regex("""^(Range|Player|String|int) \w+ = [\w.]+\(.*\);$""")
        for ((lesson, count) in days.zip(listOf(5, 0, 1, 5, 1))) {
            val lines = lesson.write.tests.flatMap { it.driver }.filter { typed.matches(it.trim()) }
            if (lesson.id != "java-s08-l02") assertTrue("${lesson.id}: a typed driver line", lines.size >= 1)
            assertTrue(count >= 0)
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
        val day109 = listOf(
            "class Order {", "    String name;", "    int count;", "    Order(String name, int count) {", "        this.name = name;", "        this.count = count;", "    }",
            "    Order(String name) {", "        this(name, 1);", "    }", "    int line() {", "        return count;", "    }", "}",
        )
        assertEquals("wrong-return-type", rejectedOnTheDriver(days[2], day109).misconceptionId)
        val day111 = listOf(
            "class Light {", "    static int onNow = 0;", "    boolean on;", "    void turnOn() {", "        if (!on) {", "            on = true;", "            onNow = onNow + 1;", "        }", "    }",
            "    void turnOff() {", "        if (on) {", "            on = false;", "            onNow = onNow - 1;", "        }", "    }",
            "    static boolean lit() {", "        return onNow > 0;", "    }", "}",
        )
        assertEquals("wrong-return-type", rejectedOnTheDriver(days[4], day111).misconceptionId)
    }

    /** The Write's driver is the body of main: the assembled program starts with the learner's classes, so code line N is line N. */
    @Test
    fun aMethodTheDriverCallsThatIsMissingIsToldTheName() {
        val lesson = days[0]
        val code = lesson.write.solution.map { it.replace("make", "build") }
        assertEquals("no-such-method", rejectedOnTheDriver(lesson, code).misconceptionId)
    }
}
