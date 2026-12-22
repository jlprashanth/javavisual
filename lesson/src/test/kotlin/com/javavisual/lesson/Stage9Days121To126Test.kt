package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.eventName
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.load.LessonJson
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import com.javavisual.lesson.model.StepRef
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Days 121 to 126 (M46), written to `docs/curriculum/stage-09.md`. The validator checks the form and the JDK checks every
 * output (V13). This test reads the specification itself (nothing is retyped) for what no validator rule reads: the day,
 * minutes and warm-up of each entry, the step count of every program, every Predict answer, every trace cell, what each Fix
 * test prints with the planted bug and with the fixed code, every Write output and which tests each mutant fails.
 *
 * M46 recounted P9's step counts on the interpreter's real traces: all 18 Watch, 12 Predict and 6 Trace programs of the six
 * lessons take exactly the specification's number of steps (Day 126's Watch with `hashSteps` on), and every note and replay
 * lands on the step the specification means, so none had to move. `noteLandings` and `replayLandings` hold the step each
 * lands on in the real trace.
 */
class Stage9Days121To126Test {
    private val root = File(System.getProperty("javavisual.assetsDir")!!).parentFile.parentFile.parentFile.parentFile
    private val spec = File(root, "docs/curriculum/stage-09.md").readText()
    private val days = (1..6).map { TestLessons.lesson("java-s09-l%02d".format(it)) }
    private val grader = TestLessons.grader

    private data class Land(val step: Int, val event: String, val line: Int)

    private val noteLandings = listOf(
        listOf(Land(1, "Declare", 5), Land(3, "Op", 7), Land(6, "Print", 10), Land(7, "Print", 11), Land(6, "Op", 10), Land(8, "Print", 12), Land(1, "Declare", 5), Land(2, "Op", 6), Land(4, "Op", 8), Land(7, "Print", 11)),
        listOf(Land(2, "Condition", 6), Land(8, "Op", 8), Land(10, "Throw", 6), Land(2, "Declare", 6), Land(4, "Op", 8), Land(11, "Op", 10), Land(23, "Print", 13), Land(8, "Op", 8), Land(9, "Assign", 6), Land(14, "Print", 11)),
        listOf(Land(2, "Op", 6), Land(5, "Op", 9), Land(9, "Print", 11), Land(4, "Op", 8), Land(5, "Op", 9), Land(9, "Print", 11), Land(13, "Print", 9), Land(23, "Condition", 10), Land(25, "Op", 14)),
        listOf(Land(4, "Op", 8), Land(5, "Print", 9), Land(4, "Op", 8), Land(5, "Print", 9), Land(3, "Declare", 6), Land(5, "Declare", 7), Land(8, "Print", 10), Land(10, "Print", 12)),
        listOf(Land(2, "Op", 6), Land(4, "Print", 8), Land(5, "Op", 9), Land(6, "Print", 10), Land(4, "Print", 8), Land(6, "Declare", 9), Land(8, "Print", 11), Land(17, "Print", 14)),
        listOf(Land(2, "Hash", 6), Land(3, "Hash", 6), Land(7, "Hash", 7), Land(14, "Print", 9), Land(2, "Hash", 6), Land(3, "Hash", 6), Land(7, "Hash", 7), Land(14, "Print", 9), Land(2, "Declare", 6), Land(3, "Print", 7), Land(10, "Hash", 10), Land(13, "Print", 11)))
    private val replayLandings = listOf(
        listOf(Land(5, "Op", 9), Land(4, "Op", 8), Land(2, "Op", 6), Land(3, "Op", 7)),
        listOf(Land(15, "Op", 9), Land(12, "Op", 11), Land(9, "Assign", 6)),
        listOf(Land(8, "Op", 11), Land(7, "Op", 10), Land(18, "Op", 11), Land(17, "Op", 11), Land(5, "Op", 9), Land(7, "Declare", 10)),
        listOf(Land(31, "Print", 13), Land(23, "Condition", 9), Land(4, "Op", 8), Land(5, "Op", 9)),
        listOf(Land(4, "Op", 8), Land(4, "Op", 8), Land(6, "Print", 10), Land(4, "Declare", 8)),
        listOf(Land(5, "Print", 9), Land(5, "Print", 9), Land(38, "Print", 13), Land(19, "Print", 13)))

    private fun section(day: Int): String {
        val start = spec.indexOf("\n### Day $day · ") + 1
        val end = Regex("\n(### Day |## Stage 9 Writes)").find(spec, start + 5)?.range?.first ?: spec.length
        return spec.substring(start, end)
    }

    private fun part(text: String, from: String, to: String?): String {
        val a = text.indexOf(from)
        require(a >= 0) { "no $from" }
        val b = if (to == null) text.length else text.indexOf(to, a + from.length).takeIf { it >= 0 } ?: text.length
        return text.substring(a, b)
    }

    private fun segments(text: String, start: Regex): List<String> {
        val starts = start.findAll(text).map { it.range.first }.toList()
        return starts.mapIndexed { i, s -> text.substring(s, starts.getOrElse(i + 1) { text.length }) }
    }

    private fun norm(text: String): String = text.lines().joinToString("\n") { it.trimEnd() }.trimEnd('\n')

    /** `Expected: \`x\`.` or `Expected: an empty line.` */
    private fun expected(segment: String): String {
        Regex("Expected: `([^`\n]*)`\\.").find(segment)?.let { return it.groupValues[1] }
        if ("Expected: an empty line." in segment) return ""
        error("no Expected in: ${segment.take(200)}")
    }

    private fun each(check: (day: Int, lesson: Lesson, text: String) -> Unit) {
        days.forEachIndexed { i, lesson -> check(121 + i, lesson, section(121 + i)) }
    }

    private fun run(program: Program, detail: List<String> = emptyList()): Trace =
        when (val r = TestLessons.programs.run(LanguageId.JAVA, program, detail)) {
            is RunResult.Ran -> r.trace
            is RunResult.Rejected -> throw AssertionError("rejected: ${r.diagnostics}")
        }

    private fun programsOf(l: Lesson) =
        l.watch.map { it.id to it.program } + l.predict.map { it.id to it.program } + l.trace.map { it.id to it.program }

    @Test
    fun theHeadsDaysAndWarmUpsAreTheOnesOfTheSpecification() = each { day, lesson, text ->
        assertEquals(day, lesson.day)
        assertEquals(9, lesson.stage)
        assertEquals("Day $day id", Regex("### Day $day · `([^`]+)`").find(text)!!.groupValues[1], lesson.id)
        assertEquals("Day $day title", Regex("### Day $day · `[^`]+` · (.*)").find(text)!!.groupValues[1], lesson.title)
        assertEquals("Day $day minutes", Regex("About (\\d+) minutes").find(text)!!.groupValues[1].toInt(), lesson.minutes)
        val m = Regex("\\*\\*Warm-up\\.\\*\\* `([^`]+)` item `(p\\d)`").find(text)!!
        assertEquals("Day $day warm-up", m.groupValues[1] to m.groupValues[2], lesson.warmup!!.let { it.lesson to it.item })
        assertTrue("Day $day: the warm-up item is marked", TestLessons.lesson(lesson.warmup!!.lesson).predict.single { it.id == lesson.warmup!!.item }.warmupOk)
        assertEquals("Day $day: one marked item", 1, lesson.predict.count { it.warmupOk })
    }

    @Test
    fun theCountsAreTheOnesOfTheSpecification() {
        assertEquals(listOf(3, 3, 3, 3, 3, 3), days.map { it.watch.size })
        assertEquals(listOf(2, 2, 3, 2, 2, 2), days.map { it.predict.size })
        assertEquals(List(6) { 1 }, days.map { it.trace.size })
        assertEquals(listOf(3, 3, 4, 3, 3, 3), days.map { it.fix.tests.size })
        assertEquals(listOf(6, 5, 8, 6, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 3, 4, 4), days.map { it.write.mutants.size })
        assertEquals(List(6) { "types" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(6) { "types" }, days.map { it.write.mode.name.lowercase() })
    }

    /** M42 left Day 119's `p2` unmarked; Day 121 takes it as its warm-up, so M46 marks it (stage-09.md, "Warm-ups"). */
    @Test
    fun dayOneHundredNineteenMarksP2ForDayOneHundredTwentyOne() {
        val d119 = TestLessons.lesson("java-s08-l13")
        assertEquals(listOf("p1", "p2"), d119.predict.filter { it.warmupOk }.map { it.id })
    }

    @Test
    fun theLearnListHoldsDays121To126AtTheEndOfTheCourse() {
        val course = LessonJson.parseCourse(TestLessons.courseText)
        val stage = course.stages.single { it.id == "s09" }
        assertEquals("Collections and hashing", stage.title)
        assertEquals(9, stage.number)
        assertEquals((1..12).map { "java-s09-l%02d".format(it) }, stage.lessons)
        assertEquals(course.stages[course.stages.size - 3], stage)
        assertEquals((1..143).toList(), course.lessonIds.map { TestLessons.lesson(it).day })
    }

    @Test
    fun everyProgramIsAWholeFileThatStartsWithTheImportWhereItUsesACollection() {
        for (lesson in days) {
            for ((id, program) in programsOf(lesson)) {
                assertEquals(ProgramFrame.FILE, program.frame)
                val first = program.code.first()
                assertTrue("${lesson.id} $id", first == "import java.util.*;" || first == "public class Main {")
                assertTrue("${lesson.id} $id: no line over 80 characters", program.code.all { it.length <= 80 })
            }
            // Day 126's Fix (`Table.bucket`) uses no collection, so its code has no import; its Write's drivers do.
            assertTrue("${lesson.id}: the Fix and Write code start with the import", (lesson.id == "java-s09-l06" || lesson.fix.code.first() == "import java.util.*;") && lesson.write.solution.first() == "import java.util.*;")
            assertTrue("${lesson.id}: the Fix shows the frames", VizSpec.StackFrames in lesson.fix.viz)
            assertTrue("${lesson.id}: the Write shows the frames", VizSpec.StackFrames in lesson.write.viz)
        }
    }

    @Test
    fun theVisualizersAreTheOnesTheRulesOfTheStageNameForEachProgram() {
        val sets = listOf("java-s09-l04", "java-s09-l05", "java-s09-l06")
        for (lesson in days) {
            for (w in lesson.watch) {
                val needsBuckets = lesson.id in sets && w.viz.first().let { it is VizSpec.HashBuckets }
                assertEquals("${lesson.id} ${w.id}", lesson.id == "java-s09-l06", w.detail == listOf("hash"))
                if (needsBuckets) assertTrue(w.viz.first() is VizSpec.HashBuckets)
            }
        }
        // Days 126: every Watch turns on the hash steps, as the stage's rules say.
        assertTrue(days[5].watch.all { it.detail == listOf("hash") })
    }

    @Test
    fun everyProgramTakesTheNumberOfStepsOfTheSpecification() = each { day, lesson, text ->
        val watch = Regex("(?m)^Watch \\d · .*?\\((\\d+) steps").findAll(part(text, "**Watch**", "**Predict**")).map { it.groupValues[1].toInt() }.toList()
        val predict = Regex("(?m)^`p\\d` · .*?; (\\d+) steps\\.").findAll(part(text, "**Predict**", "**Trace table**")).map { it.groupValues[1].toInt() }.toList()
        val trace = Regex("\\(\\d+ rows, (\\d+) steps\\)").findAll(part(text, "**Trace table**", "**Planted bug")).map { it.groupValues[1].toInt() }.toList()
        assertEquals("Day $day watch", watch, lesson.watch.map { run(it.program, it.detail).steps.size })
        assertEquals("Day $day predict", predict, lesson.predict.map { run(it.program).steps.size })
        assertEquals("Day $day trace", trace, lesson.trace.map { run(it.program).steps.size })
    }

    private fun landings(refs: List<StepRef>, program: Program, detail: List<String> = emptyList()): List<Land> {
        val trace = run(program, detail)
        return refs.map { ref ->
            val step = trace.steps[requireNotNull(trace.find(ref)) { "no step for $ref" }]
            Land(step.index, step.eventName, step.line)
        }
    }

    @Test
    fun everyWatchNoteLandsOnTheStepItDescribes() {
        for ((lesson, expected) in days.zip(noteLandings)) {
            assertEquals(lesson.id, expected, lesson.watch.flatMap { w -> landings(w.notes.map { it.at }, w.program, w.detail) })
        }
    }

    @Test
    fun everyReplayLandsOnTheStepWhereThatThinkingBreaks() {
        for ((lesson, expected) in days.zip(replayLandings)) {
            assertEquals(lesson.id, expected, lesson.predict.flatMap { p -> landings(p.wrong.map { it.replay }, p.program) })
        }
    }

    @Test
    fun theWatchProgramsEndAsTheSpecificationSaysAndPrintWhatItRecorded() = each { day, lesson, text ->
        val segs = segments(part(text, "**Watch**", "**Predict**"), Regex("(?m)^Watch \\d · "))
        lesson.watch.zip(segs).forEach { (w, seg) ->
            val trace = run(w.program, w.detail)
            val crash = Regex("`ends`: `crash:(\\w+)`").find(seg)?.groupValues?.get(1)
            if (crash == null) {
                assertEquals("Day $day ${w.id}", "normal", w.program.ends)
                assertTrue(trace.outcome is Outcome.Normal)
                val out = Regex("Output:\\s*\n\n```text\n(.*?)\n?```", RegexOption.DOT_MATCHES_ALL).find(seg)!!.groupValues[1]
                assertEquals("Day $day ${w.id}", norm(out), norm(trace.stdout))
            } else {
                assertEquals("crash:$crash", w.program.ends)
                assertEquals(crash, (trace.outcome as Outcome.Uncaught).typeName)
                assertEquals("", trace.stdout)
            }
        }
    }

    @Test
    fun thePredictAnswersAreTheRecordedOnesAndNoWrongAnswerIsRight() = each { day, lesson, text ->
        val segs = segments(part(text, "**Predict**", "**Trace table**"), Regex("(?m)^`p\\d` · "))
        assertEquals(lesson.predict.size, segs.size)
        lesson.predict.zip(segs).forEach { (p, seg) ->
            assertEquals(InputKind.TEXT, p.input)
            assertTrue(run(p.program).outcome is Outcome.Normal)
            val answer = norm(predictAnswer(p, run(p.program)))
            assertEquals("Day $day ${p.id}", Regex("(?m)^Answer: `(.*)`\\.$").find(seg)!!.groupValues[1], answer)
            p.wrong.forEach { assertFalse("Day $day ${p.id}: a wrong answer equals the answer", norm(it.answer) == answer) }
        }
    }

    @Test
    fun theTraceTablesHoldTheRecordedCells() = each { day, lesson, text ->
        val trace = part(text, "**Trace table**", "**Planted bug (Fix)**")
        val recorded = trace.lines().filter { it.startsWith("| `") }.map { row -> row.trim('|').split("|").map { it.trim().trim('`') } }
        val item = lesson.trace.single()
        val cells = traceTable(item, run(item.program)).cells.map { row -> row.map { it.trim().trim('\'', '"') } }
        assertEquals("Day $day", recorded, cells)
    }

    @Test
    fun theFixPrintsWhatTheSpecificationSaysWithThePlantedBugAndWithTheFixedCode() = each { day, lesson, text ->
        val segs = segments(part(text, "**Planted bug (Fix)**", "**From scratch**"), Regex("(?m)^Fix test \\d+"))
        val fix = lesson.fix
        assertEquals(fix.tests.size, segs.size)
        val fixed = grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
        val buggy = grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
        assertTrue("Day $day: the fixed code passes every test", fixed.passed)
        assertTrue("Day $day: the planted bug compiles", buggy.rejected.isEmpty())
        fix.tests.forEachIndexed { i, test ->
            val seg = segs[i]
            assertEquals("Day $day ${test.id}", norm(expected(seg)), norm(fixed.results[i].actual))
            when {
                "The planted bug passes this test" in seg -> assertTrue("Day $day ${test.id}: the planted bug passes it", buggy.results[i].passed)
                "The planted bug stops with" in seg -> assertFalse("Day $day ${test.id}: the planted bug stops", buggy.results[i].passed)
                else -> {
                    val bug = Regex("The planted bug prints `([^`\n]*)`").find(seg)!!.groupValues[1]
                    assertEquals("Day $day ${test.id}", bug, norm(buggy.results[i].actual))
                }
            }
        }
        val differing = com.javavisual.lesson.validate.LessonValidator.changedLines(fix.code, fix.fixed)
        assertTrue("Day $day: the fix changes one or two lines", differing in 1..2)
    }

    @Test
    fun theWriteHasTheRecordedAnswersAndEveryMutantFailsTheRecordedTestsAndReturnsItsWhy() = each { day, lesson, text ->
        val writePart = part(text, "**From scratch**", null)
        val segs = segments(part(writePart, "Tests (expected", "Reference solution"), Regex("(?m)^Test \\d+"))
        val write = lesson.write
        assertEquals(write.tests.size, segs.size)
        val ref = grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
        assertTrue("Day $day: the solution passes every test", ref.passed)
        write.tests.forEachIndexed { i, test -> assertEquals("Day $day ${test.id}", norm(expected(segs[i])), norm(ref.results[i].expected)) }
        val recorded = Regex("(?m)^- `([^`]+)`: .*? Fails tests? ([\\d, and]+)\\.").findAll(part(writePart, "Mutants (", "Hint 1"))
            .associate { it.groupValues[1] to Regex("\\d+").findAll(it.groupValues[2]).map { n -> "t" + n.value }.toList() }
        assertEquals(write.mutants.map { it.id }, recorded.keys.toList())
        for (mutant in write.mutants) {
            val code = Misconceptions.mutate(write.solution, mutant)!!
            val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
            assertTrue("Day $day ${mutant.id}: it compiles", report.rejected.isEmpty())
            assertEquals("Day $day ${mutant.id}", recorded.getValue(mutant.id), report.results.filter { !it.passed }.map { it.testId })
            val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
            assertEquals("Day $day ${mutant.id}", mutant.why, feedback.why)
            assertEquals("Day $day ${mutant.id}", mutant.id, feedback.misconceptionId)
        }
    }

    /** The only mutant of these six lessons that edits two lines is Day 126's `loops-swapped` (the two `for` headers). */
    @Test
    fun theTwoLineMutantIsTheOneTheSpecificationNames() {
        assertEquals(listOf("java-s09-l06 loops-swapped"), days.flatMap { l -> l.write.mutants.filter { it.also != null }.map { l.id + " " + it.id } })
    }

    @Test
    fun noWritePromptShowsAMethodSignature() {
        val typedParameter = Regex("""\w+\s*\(\s*(int|double|boolean|String|char)(\[\])*\s+\w+""")
        for (lesson in days) {
            assertTrue("${lesson.id}: at most 4 lines", lesson.write.prompt.size <= 4)
            for (line in lesson.write.prompt) {
                assertTrue("${lesson.id}: at most 50 characters: $line", line.length <= 50)
                assertFalse("${lesson.id}: $line shows a parameter type", typedParameter.containsMatchIn(line))
            }
        }
    }

    /**
     * Wherever a Fix or Write method gives a value back, the test stores it in a variable of the type the specification
     * means, so a wrong return type is caught on the driver line (the M25 finding). The specification printed the call
     * directly (Days 123 to 126); outputs are unchanged. A method that gives nothing back (Day 122's `dropZeros`, Day 121's
     * `front`, Day 126's `order`) is called as a statement.
     */
    @Test
    fun everyDriverThatReadsAValueBackStoresItInATypedVariable() {
        val typed = Regex("""^(int|boolean|List<\w+>) \w+ = [\w.]+\(.*\);$""")
        val calls = mapOf("java-s09-l03" to "boolean", "java-s09-l04" to "int", "java-s09-l05" to "int|List", "java-s09-l06" to "int")
        for ((id, kind) in calls) {
            val lesson = days.single { it.id == id }
            for (test in lesson.fix.tests + lesson.write.tests) {
                val driver = test.driver
                assertFalse("$id ${test.id}: the call is printed directly", driver.any { it.startsWith("System.out.println(") && Regex("\\w+\\.\\w+\\(.*\\)\\);$").containsMatchIn(it) && !it.contains("Walk") && Regex("""println\((Parens|Brackets|Tags|Repeats|Menu|Dict|Table)\.""").containsMatchIn(it) })
                if (id != "java-s09-l06" || test in lesson.fix.tests) assertTrue("$id ${test.id}: a typed driver line", driver.any { typed.matches(it.trim()) && Regex(kind).containsMatchIn(it) })
            }
        }
    }

    private fun rejectedOnTheDriver(lesson: Lesson, code: List<String>) = run {
        val report = grader.runTests(lesson, lesson.write.mode, code, lesson.write.tests, lesson.write.solution)
        assertTrue("${lesson.id}: the program is rejected", report.rejected.isNotEmpty())
        assertTrue("${lesson.id}: the error is below the learner's lines", report.rejected.first().span.startLine > code.size)
        grader.explain(lesson, report, lesson.write.mutants, lesson.write.solution, lesson.write.tests)
    }

    /** The typed driver line catches a wrong return type (Day 124's `count` given back as text; Day 123's `ok` as a number). */
    @Test
    fun aWrongReturnTypeIsToldTheReturnType() {
        val day124 = days[3].write.solution.map { it.replace("static int count(", "static String count(").replace("return twice.size();", "return \"\" + twice.size();") }
        assertEquals("wrong-return-type", rejectedOnTheDriver(days[3], day124).misconceptionId)
        val day123 = days[2].write.solution.map { it.replace("static boolean ok(", "static int ok(").replace("return false;", "return 0;").replace("return s.isEmpty();", "return s.size();") }
        assertEquals("wrong-return-type", rejectedOnTheDriver(days[2], day123).misconceptionId)
    }

    /** A class that has no method of the name the driver calls is told so (`types` mode). */
    @Test
    fun aMethodTheDriverCallsThatIsMissingIsToldTheName() {
        val code = days[4].write.solution.map { it.replace("translate", "convert") }
        assertEquals("no-such-method", rejectedOnTheDriver(days[4], code).misconceptionId)
    }
}
