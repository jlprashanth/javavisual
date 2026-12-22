package com.javavisual.lesson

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
 * Days 144 to 148 (M54), written to `docs/curriculum/stage-11.md`, checked as [Stage11Days139To143Test] checks the days
 * before them; the specification is read, nothing is retyped.
 *
 * P11 counted steps with its own counter; every count holds on the interpreter's traces and no reference had to move.
 * `noteLandings` and `replayLandings` hold the step each reference lands on in the real trace. Where the specification
 * printed a method's answer directly, the driver stores it in a typed variable first, so that a wrong return type is told
 * as one. Day 148's Write is in `file` mode: its tests replace the list of orders.
 */
class Stage11Days144To148Test {
    private val root = File(System.getProperty("javavisual.assetsDir")!!).parentFile.parentFile.parentFile.parentFile
    private val spec = File(root, "docs/curriculum/stage-11.md").readText()
    private val days = (6..10).map { TestLessons.lesson("java-s11-l%02d".format(it)) }
    private val grader = TestLessons.grader

    private data class Land(val step: Int, val event: String, val line: Int)

    private val noteLandings = listOf(
        listOf(Land(1, "Call", 6), Land(4, "Call", 6), Land(14, "Print", 7), Land(18, "Declare", 6), Land(33, "Declare", 7), Land(34, "Print", 8), Land(6, "Declare", 6), Land(15, "Pipe", 7), Land(17, "Print", 11)),
        listOf(Land(5, "Pipe", 9), Land(18, "Declare", 10), Land(20, "Print", 12), Land(2, "Return", 7), Land(5, "Return", 7), Land(20, "Print", 8), Land(3, "Pipe", 7), Land(20, "Print", 9)),
        listOf(Land(1, "Declare", 5), Land(3, "Print", 7), Land(4, "Print", 8), Land(12, "Declare", 6), Land(22, "Declare", 9), Land(23, "Print", 12), Land(3, "Call", 7), Land(6, "Print", 8), Land(7, "Throw", 9)),
        listOf(Land(5, "Condition", 8), Land(9, "Assign", 9), Land(22, "Print", 12), Land(4, "Pipe", 7), Land(10, "Pipe", 8), Land(30, "Print", 10), Land(21, "Declare", 6), Land(23, "Call", 9), Land(29, "Pipe", 10), Land(40, "Print", 12)),
        listOf(Land(17, "Call", 7), Land(26, "Call", 22), Land(39, "Print", 9), Land(26, "Pipe", 9), Land(22, "Pipe", 10), Land(37, "Print", 13), Land(18, "Pipe", 6), Land(29, "Call", 7), Land(35, "Print", 15)))
    private val replayLandings = listOf(
        listOf(Land(12, "Declare", 7), Land(8, "Call", 6), Land(7, "Call", 6), Land(7, "Call", 6)),
        listOf(Land(17, "Print", 10), Land(6, "Pipe", 8), Land(7, "Print", 9), Land(4, "Pipe", 8)),
        listOf(Land(5, "Declare", 6), Land(6, "Declare", 7), Land(4, "Return", 7), Land(6, "Declare", 8)),
        listOf(Land(24, "Pipe", 7), Land(3, "Pipe", 7), Land(7, "Pipe", 8), Land(5, "Call", 8)),
        listOf(Land(46, "Pipe", 13), Land(28, "Declare", 8), Land(21, "Return", 5)))

    private fun section(day: Int): String {
        val start = spec.indexOf("\n### Day $day · ") + 1
        val end = Regex("\n(### Day |## Stage 11 Writes)").find(spec, start + 5)?.range?.first ?: spec.length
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
        Regex("Expected: ``\\.").find(segment)?.let { return "" }
        Regex("(?m)^Test \\d+: .* → `([^`\n]*)`$").find(segment)?.let { return it.groupValues[1] }
        Regex("Expected:\\n\\n```text\\n(.*?)\\n?```", RegexOption.DOT_MATCHES_ALL).find(segment)?.let { return it.groupValues[1] }
        if ("Expected: an empty line." in segment) return ""
        error("no Expected in: ${segment.take(200)}")
    }

    private fun each(check: (day: Int, lesson: Lesson, text: String) -> Unit) {
        days.forEachIndexed { i, lesson -> check(144 + i, lesson, section(144 + i)) }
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
        assertEquals(11, lesson.stage)
        assertEquals("Day $day id", Regex("### Day $day · `([^`]+)`").find(text)!!.groupValues[1], lesson.id)
        assertEquals("Day $day title", Regex("### Day $day · `[^`]+` · (.*)").find(text)!!.groupValues[1], lesson.title)
        assertEquals("Day $day minutes", Regex("About (\\d+) minutes").find(text)!!.groupValues[1].toInt(), lesson.minutes)
        val m = Regex("(?m)^\\| $day \\| `([^`]+)` `(p\\d)` \\|").find(spec)!!
        assertEquals("Day $day warm-up", m.groupValues[1] to m.groupValues[2], lesson.warmup!!.let { it.lesson to it.item })
        assertTrue("Day $day: the warm-up item is marked", TestLessons.lesson(lesson.warmup!!.lesson).predict.single { it.id == lesson.warmup!!.item }.warmupOk)
        assertEquals("Day $day: one marked item", 1, lesson.predict.count { it.warmupOk })
    }

    @Test
    fun theCountsAreTheOnesOfTheSpecification() {
        assertEquals(List(5) { 3 }, days.map { it.watch.size })
        assertEquals(List(5) { 2 }, days.map { it.predict.size })
        assertEquals(List(5) { 1 }, days.map { it.trace.size })
        assertEquals(List(5) { 3 }, days.map { it.fix.tests.size })
        assertEquals(List(5) { 6 }, days.map { it.write.tests.size })
        assertEquals(listOf(4, 4, 4, 4, 5), days.map { it.write.mutants.size })
        assertEquals(List(5) { "types" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(4) { "types" } + "file", days.map { it.write.mode.name.lowercase() })
    }

    @Test
    fun everyProgramIsAWholeFileWithNoLongLineAndStreamsShowThePipelineFirst() {
        for (lesson in days) {
            for ((id, program) in programsOf(lesson)) {
                assertEquals(ProgramFrame.FILE, program.frame)
                assertTrue("${lesson.id} $id: no line over 80 characters", program.code.all { it.length <= 80 })
            }
            // Every program with a stream shows the pipeline first; Day 146's two programs without one do not have it.
            for ((id, program, viz) in lesson.watch.map { Triple(it.id, it.program, it.viz) } +
                lesson.predict.map { Triple(it.id, it.program, it.viz) } + lesson.trace.map { Triple(it.id, it.program, it.viz) }) {
                val stream = program.code.any { ".stream()" in it || "IntStream." in it }
                assertEquals("${lesson.id} $id", stream, viz.first() == VizSpec.StreamPipeline)
            }
            assertEquals(VizSpec.StreamPipeline, lesson.fix.viz.first())
            assertEquals(VizSpec.StreamPipeline, lesson.write.viz.first())
        }
    }

    @Test
    fun everyProgramTakesTheNumberOfStepsOfTheSpecification() = each { day, lesson, text ->
        val watch = Regex("(?m)^Watch \\d · .*?\\((\\d+) steps").findAll(part(text, "**Watch**", "**Predict**")).map { it.groupValues[1].toInt() }.toList()
        val predict = Regex("(?m)^`p\\d` · .*?; (\\d+) steps[;.]").findAll(part(text, "**Predict**", "**Trace table**")).map { it.groupValues[1].toInt() }.toList()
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
    fun theWatchProgramsEndNormallyAndPrintWhatTheSpecificationRecorded() = each { day, lesson, text ->
        val segs = segments(part(text, "**Watch**", "**Predict**"), Regex("(?m)^Watch \\d · "))
        lesson.watch.zip(segs).forEach { (w, seg) ->
            val trace = run(w.program, w.detail)
            val ends = Regex("`ends`: `([^`]+)`").find(seg.lineSequence().first())?.groupValues?.get(1) ?: "normal"
            assertEquals("Day $day ${w.id}", ends, w.program.ends)
            if (ends == "normal") assertTrue(trace.outcome is Outcome.Normal)
            else assertEquals("crash:" + (trace.outcome as Outcome.Uncaught).typeName, ends)
            val out = Regex("Output:\\s*\n\n```text\n(.*?)\n?```", RegexOption.DOT_MATCHES_ALL).find(seg)!!.groupValues[1]
            assertEquals("Day $day ${w.id}", norm(out), norm(trace.stdout))
        }
    }

    @Test
    fun thePredictAnswersAreTheRecordedOnesAndNoWrongAnswerIsRight() = each { day, lesson, text ->
        val segs = segments(part(text, "**Predict**", "**Trace table**"), Regex("(?m)^`p\\d` · "))
        assertEquals(lesson.predict.size, segs.size)
        lesson.predict.zip(segs).forEach { (p, seg) ->
            assertEquals(InputKind.TEXT, p.input)
            val ask = Regex("how many steps match line (\\d+), event (\\w+)").find(seg)
            assertEquals("Day $day ${p.id}", ask != null, p.ask.kind == AskKind.COUNT)
            assertTrue(run(p.program).outcome is Outcome.Normal)
            val answer = norm(predictAnswer(p, run(p.program)))
            assertEquals("Day $day ${p.id}", Regex("(?m)^Answer: `(.*?)`(?:\\.| \\()").find(seg)!!.groupValues[1], answer)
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
                    val bug = (Regex("The planted bug prints `([^`\n]*)`").find(seg)?.groupValues?.get(1)
                        ?: Regex("The planted bug prints:\\n\\n```text\\n(.*?)\\n?```", RegexOption.DOT_MATCHES_ALL).find(seg)!!.groupValues[1])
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

    @Test
    fun aMethodWithTheWrongReturnTypeIsToldSo() {
        val changes = listOf(
            0 to ("static String longest" to "static int longest"),
            1 to ("static Map<Integer, Long> count" to "static List<Integer> count"),
            2 to ("static String best" to "static int best"),
            3 to ("static List<Integer> low" to "static int low"))
        for ((i, change) in changes) {
            val lesson = days[i]
            val write = lesson.write
            val (from, to) = change
            assertTrue(write.solution.any { from in it })
            var code = write.solution.map { it.replace(from, to) }
            // A body that fits the new type, so that only the caller is wrong.
            val body = if (to.startsWith("static List")) "        return new ArrayList<>();" else "        return 0;"
            code = code.take(code.indexOfFirst { to in it } + 1) + listOf(body, "    }", "}")
            val report = grader.runTests(lesson, write.mode, code, write.tests, write.solution)
            val feedback = grader.explain(lesson, report, write.mutants, write.solution, write.tests)
            assertEquals(lesson.id, "wrong-return-type", feedback.misconceptionId)
        }
    }
}
