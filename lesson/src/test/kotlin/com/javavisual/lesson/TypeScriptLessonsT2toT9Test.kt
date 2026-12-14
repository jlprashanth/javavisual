package com.javavisual.lesson

import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.predictAnswer
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.ProgramFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * TS6: lessons T1 to T9 as `docs/curriculum/typescript.md` specifies them. The expected values (outputs of the
 * Watch programs, Predict answers, trace tables, outputs of every Fix and Write test, which tests each mutant fails)
 * are read from that file, where TS5 recorded them from Node.js; no lesson is retyped here. Together with
 * `TypeScriptLessonsTest` (the validator, and Node.js and tsc on every program) this is the acceptance of TS6.
 */
class TypeScriptLessonsT2toT9Test {
    private val root = File(System.getProperty("javavisual.assetsDir")!!).parentFile.parentFile.parentFile.parentFile
    private val spec = File(root, "docs/curriculum/typescript.md").readText()

    private fun section(n: Int): String {
        val start = spec.indexOf("\n### T$n · ") + 1
        val end = Regex("\n##+ ").find(spec, start + 5)?.range?.first ?: spec.length
        return spec.substring(start, end)
    }

    private fun part(text: String, from: String, to: String?): String {
        val a = text.indexOf(from)
        require(a >= 0) { "no $from" }
        val b = if (to == null) text.length else text.indexOf(to, a + from.length).takeIf { it >= 0 } ?: text.length
        return text.substring(a, b)
    }

    private fun norm(s: String) = s.lines().joinToString("\n") { it.trimEnd() }.trimEnd('\n')

    /** The value after `label` in a segment: `label: \`x\`.` or `label:` and a text block. */
    private fun value(segment: String, label: String): String {
        Regex("$label: `([^`\n]*)`\\.").find(segment)?.let { return it.groupValues[1] }
        Regex("$label:\\s*\n\n```text\n(.*?)\n?```", RegexOption.DOT_MATCHES_ALL).find(segment)?.let { return it.groupValues[1] }
        error("no $label in: ${segment.take(200)}")
    }

    private fun segments(text: String, start: Regex): List<String> {
        val starts = start.findAll(text).map { it.range.first }.toList()
        return starts.mapIndexed { i, s -> text.substring(s, starts.getOrElse(i + 1) { text.length }) }
    }

    private val lessons: List<Lesson> = (2..9).map { TsLessons.lesson("typescript-s01-l%02d".format(it)) }

    private fun each(check: (n: Int, lesson: Lesson, spec: String) -> Unit) {
        lessons.forEachIndexed { i, lesson -> check(i + 2, lesson, section(i + 2)) }
    }

    @Test
    fun theLessonsAreDaysTwoToNineWithTheWarmUpsTheSpecificationNames() = each { n, lesson, text ->
        assertEquals(n, lesson.day)
        val m = Regex("\\*\\*Warm-up\\.\\*\\* `(typescript-s01-l\\d+)` item `(p\\d)`").find(text)!!
        assertEquals(m.groupValues[1], lesson.warmup!!.lesson)
        assertEquals(m.groupValues[2], lesson.warmup!!.item)
        assertEquals("T$n minutes", Regex("About (\\d+) minutes").find(text)!!.groupValues[1].toInt(), lesson.minutes)
    }

    @Test
    fun theWatchProgramsPrintWhatTheSpecificationRecorded() = each { n, lesson, text ->
        val watch = part(text, "**Watch**", "**Predict**")
        val segs = segments(watch, Regex("(?m)^Watch \\d · "))
        assertEquals(3, segs.size)
        lesson.watch.zip(segs).forEach { (w, seg) ->
            assertEquals("T$n ${w.id}", norm(value(seg, "Output")), norm(TsLessons.trace(w.program).stdout))
        }
    }

    @Test
    fun thePredictAnswersAreTheRecordedOnesAndNoWrongAnswerIsRight() = each { n, lesson, text ->
        val predict = part(text, "**Predict**", "**Trace table**")
        val segs = segments(predict, Regex("(?m)^`p\\d` · "))
        assertEquals(lesson.predict.size, segs.size)
        lesson.predict.zip(segs).forEach { (p, seg) ->
            val answer = norm(predictAnswer(p, TsLessons.trace(p.program)))
            assertEquals("T$n ${p.id}", norm(value(seg, "Answer")), answer)
            p.wrong.forEach { assertTrue("T$n ${p.id}: a wrong answer equals the answer", norm(it.answer) != answer) }
        }
    }

    @Test
    fun theTraceTablesHoldTheRecordedCells() = each { n, lesson, text ->
        val trace = part(text, "**Trace table**", "**Planted bug (Fix)**")
        val recorded = trace.lines().filter { it.startsWith("| `") }.map { row -> row.trim('|').split("|").map { it.trim().trim('`') } }
        val item = lesson.trace.single()
        val cells = traceTable(item, TsLessons.trace(item.program)).cells.map { row -> row.map { it.trim() } }
        assertEquals("T$n", recorded, cells)
    }

    @Test
    fun theFixFailsExactlyWhereTheSpecificationSaysAndTheFixedCodePrintsTheRecordedOutput() = each { n, lesson, text ->
        val fixPart = part(text, "**Planted bug (Fix)**", "**From scratch**")
        val segs = segments(fixPart, Regex("(?m)^Fix test \\d+"))
        val fix = lesson.fix
        assertEquals(fix.tests.size, segs.size)
        val fixed = TsLessons.grader.runTests(lesson, fix.mode, fix.fixed, fix.tests, fix.fixed)
        val buggy = TsLessons.grader.runTests(lesson, fix.mode, fix.code, fix.tests, fix.fixed)
        assertTrue(buggy.rejected.isEmpty())
        fix.tests.forEachIndexed { i, test ->
            assertTrue("T$n ${test.id}: the fixed code passes", fixed.results[i].passed)
            assertEquals("T$n ${test.id}", norm(value(segs[i], "Expected")), norm(fixed.results[i].expected))
            assertEquals("T$n ${test.id}: the planted bug passes it", "passes this test" in segs[i], buggy.results[i].passed)
        }
        val differing = fix.code.zip(fix.fixed).count { (a, b) -> a != b } + kotlin.math.abs(fix.code.size - fix.fixed.size)
        assertTrue("T$n: the fix changes one or two lines", differing in 1..2)
    }

    @Test
    fun theWriteHasTheRecordedAnswersAndEveryMutantFailsTheRecordedTestsAndReturnsItsWhy() = each { n, lesson, text ->
        val writePart = part(text, "**From scratch**", null)
        val tests = part(writePart, "Tests (expected", "Reference solution")
        val segs = segments(tests, Regex("(?m)^Test \\d+"))
        val write = lesson.write
        assertEquals(write.tests.size, segs.size)
        val ref = TsLessons.grader.runTests(lesson, write.mode, write.solution, write.tests, write.solution)
        assertTrue("T$n: the solution passes", ref.passed)
        write.tests.forEachIndexed { i, test -> assertEquals("T$n ${test.id}", norm(value(segs[i], "Expected")), norm(ref.results[i].expected)) }
        val recorded = Regex("(?m)^- `([^`]+)`: .*? Fails tests? ([\\d, ]+)\\.").findAll(part(writePart, "Mutants (", "Hint 1"))
            .associate { it.groupValues[1] to it.groupValues[2].split(",").map { s -> "t" + s.trim() } }
        assertEquals(write.mutants.map { it.id }, recorded.keys.toList())
        for (mutant in write.mutants) {
            val code = Misconceptions.mutate(write.solution, mutant)!!
            val report = TsLessons.grader.runTests(lesson, write.mode, code, write.tests, write.solution)
            assertTrue("T$n ${mutant.id}: it compiles", report.rejected.isEmpty())
            assertEquals("T$n ${mutant.id}", recorded.getValue(mutant.id), report.results.filter { !it.passed }.map { it.testId })
            val feedback = TsLessons.grader.explain(lesson, report, write.mutants, write.solution, write.tests)
            assertEquals("T$n ${mutant.id}", mutant.why, feedback.why)
            assertEquals("T$n ${mutant.id}", mutant.id, feedback.misconceptionId)
        }
    }

    @Test
    fun noProgramNeedsMoreStepsThanTheSpecificationCounted() = each { n, lesson, _ ->
        fun steps(p: Program) = TsLessons.trace(p).steps.size
        assertTrue("T$n", lesson.watch.all { steps(it.program) <= 200 } && lesson.predict.all { steps(it.program) <= 200 })
        assertEquals(ProgramFrame.BODY, lesson.watch[0].program.frame)
    }
}
