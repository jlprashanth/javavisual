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
 * Days 133 to 138 (M49), written to `docs/curriculum/stage-10.md`. The validator checks the form and the JDK checks every
 * output (V13). This test reads the specification itself (nothing is retyped) for what no validator rule reads: the day,
 * minutes and warm-up of each entry, the step count of every program, every Predict answer, every trace cell, what each Fix
 * test prints with the planted bug and with the fixed code, every Write output and which tests each mutant fails.
 *
 * M47 recounted P9's step counts on the interpreter's real traces (Day 127's Watch with `hashSteps` on): every program takes
 * exactly the specification's number of steps. Five notes of Day 128 (three) and Day 130 (two) were moved to the step they
 * describe, see `PROGRESS.md`. `noteLandings` and `replayLandings` hold the step each reference lands on in the real trace. `noteLandings` and `replayLandings` hold the step each
 * lands on in the real trace.
 */
class Stage10Days133To138Test {
    private val root = File(System.getProperty("javavisual.assetsDir")!!).parentFile.parentFile.parentFile.parentFile
    private val spec = File(root, "docs/curriculum/stage-10.md").readText()
    private val days = (1..6).map { TestLessons.lesson("java-s10-l%02d".format(it)) }
    private val grader = TestLessons.grader

    private data class Land(val step: Int, val event: String, val line: Int)

    private val noteLandings = listOf(
        listOf(Land(3, "Print", 5), Land(4, "Throw", 6), Land(5, "Unwind", 6), Land(3, "Throw", 3), Land(4, "Unwind", 3), Land(5, "Unwind", 9), Land(19, "Throw", 3), Land(20, "Unwind", 3), Land(21, "Unwind", 9), Land(22, "Unwind", 17)),
        listOf(Land(4, "Throw", 7), Land(5, "Catch", 9), Land(6, "Print", 10), Land(7, "Print", 12), Land(5, "Print", 8), Land(6, "Print", 12), Land(12, "Throw", 3), Land(14, "Catch", 13), Land(17, "Condition", 10), Land(22, "Catch", 15)),
        listOf(Land(3, "Finally", 7), Land(8, "Catch", 5), Land(10, "Finally", 7), Land(7, "Throw", 4), Land(8, "Finally", 5), Land(11, "Catch", 14), Land(3, "Finally", 7), Land(5, "Declare", 13), Land(11, "Finally", 7)),
        listOf(Land(1, "Call", 4), Land(7, "Throw", 6), Land(9, "Catch", 15), Land(4, "Print", 12), Land(7, "Throw", 6), Land(9, "Unwind", 13), Land(14, "Throw", 5), Land(16, "Catch", 15), Land(23, "Catch", 15)),
        listOf(Land(9, "Condition", 14), Land(11, "Print", 6), Land(11, "Call", 15), Land(13, "Throw", 25), Land(15, "Catch", 7), Land(4, "Call", 23), Land(15, "Catch", 7)),
        listOf(Land(13, "Print", 11), Land(19, "Catch", 12), Land(17, "Throw", 5), Land(19, "Catch", 17), Land(26, "Catch", 15)))
    private val replayLandings = listOf(
        listOf(Land(13, "Throw", 5), Land(10, "Print", 5), Land(20, "Throw", 3), Land(22, "Unwind", 11)),
        listOf(Land(15, "Catch", 10), Land(16, "Assign", 11), Land(11, "Catch", 8), Land(7, "Catch", 6)),
        listOf(Land(3, "Finally", 5), Land(3, "Finally", 5), Land(9, "Finally", 5), Land(4, "Finally", 5)),
        listOf(Land(18, "Unwind", 12), Land(19, "Catch", 19), Land(8, "Throw", 4), Land(8, "Throw", 4)),
        listOf(Land(13, "Print", 14), Land(10, "Throw", 4), Land(27, "Throw", 4), Land(30, "Print", 15)),
        listOf(Land(30, "Return", 7), Land(23, "Catch", 15), Land(19, "Catch", 18), Land(20, "Assign", 19)))

    private fun section(day: Int): String {
        val start = spec.indexOf("\n### Day $day · ") + 1
        val end = Regex("\n(### Day |## Stage 10 Writes)").find(spec, start + 5)?.range?.first ?: spec.length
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
        days.forEachIndexed { i, lesson -> check(133 + i, lesson, section(133 + i)) }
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
        assertEquals(10, lesson.stage)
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
        assertEquals(listOf(3, 3, 3, 3, 3, 2), days.map { it.watch.size })
        assertEquals(List(6) { 2 }, days.map { it.predict.size })
        assertEquals(List(6) { 1 }, days.map { it.trace.size })
        assertEquals(listOf(4, 4, 3, 4, 3, 3), days.map { it.fix.tests.size })
        assertEquals(listOf(7, 8, 6, 8, 6, 6), days.map { it.write.tests.size })
        assertEquals(listOf(4, 3, 4, 5, 4, 4), days.map { it.write.mutants.size })
        assertEquals(List(6) { "types" }, days.map { it.fix.mode.name.lowercase() })
        assertEquals(List(5) { "types" } + "file", days.map { it.write.mode.name.lowercase() })
    }

    @Test
    fun everyProgramIsAWholeFileThatStartsWithTheImportWhereItUsesACollection() {
        for (lesson in days) {
            for ((id, program) in programsOf(lesson)) {
                assertEquals(ProgramFrame.FILE, program.frame)
                val first = program.code.first()
                assertTrue("${lesson.id} $id", first == "import java.io.IOException;" || first == "public class Main {")
                assertTrue("${lesson.id} $id: no line over 80 characters", program.code.all { it.length <= 80 })
            }
            val io = lesson.id == "java-s10-l04"
            assertEquals("${lesson.id}: the Fix code starts with the import", io, lesson.fix.code.first() == "import java.io.IOException;")
            assertEquals("${lesson.id}: the Write code starts with the import", io, lesson.write.solution.first() == "import java.io.IOException;")
            assertTrue("${lesson.id}: the Fix shows the unwinding", VizSpec.ExceptionUnwind in lesson.fix.viz)
            assertTrue("${lesson.id}: the Write shows the unwinding", VizSpec.ExceptionUnwind in lesson.write.viz)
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
    fun theWatchProgramsEndAsTheSpecificationSaysAndPrintWhatItRecorded() = each { day, lesson, text ->
        val segs = segments(part(text, "**Watch**", "**Predict**"), Regex("(?m)^Watch \\d · "))
        lesson.watch.zip(segs).forEach { (w, seg) ->
            val trace = run(w.program, w.detail)
            val crash = Regex("`ends`: `crash:(\\w+)`").find(seg)?.groupValues?.get(1)
            if (crash == null) assertEquals("Day $day ${w.id}", "normal", w.program.ends)
            else {
                assertEquals("crash:$crash", w.program.ends)
                assertEquals(crash, (trace.outcome as Outcome.Uncaught).typeName)
            }
            if (crash == null) assertTrue(trace.outcome is Outcome.Normal)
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
            val crash = Regex("`ends`: `crash:(\\w+)`").find(seg.lines().first())?.groupValues?.get(1)
            if (crash == null) assertTrue(run(p.program).outcome is Outcome.Normal)
            else assertEquals(crash, (run(p.program).outcome as Outcome.Uncaught).typeName)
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

}
