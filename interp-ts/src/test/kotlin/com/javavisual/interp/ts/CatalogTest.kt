package com.javavisual.interp.ts

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Frame
import com.javavisual.trace.Limits
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Step
import com.javavisual.trace.LoopPhase
import com.javavisual.trace.Event
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.Variable
import com.javavisual.trace.brief
import com.javavisual.trace.show
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Runs every catalog case of the implemented levels (INTERPRETER_SPEC section 9). The
 * markdown files are the test data; nothing from them is retyped here.
 */
class CatalogTest {
    // IMPLEMENTED_LEVELS and SPECIAL_LIMITS live in CatalogParser, so that the on-device check reads the same list.
    private val runtime = TsRuntime()
    private val cases = CatalogParser.all.filter { it.level in CatalogParser.IMPLEMENTED_LEVELS || it.level == "ALL" }
    private val runCases = cases.filter { it.kind == "run" }

    @Test
    fun theImplementedLevelsHaveCases() {
        assertEquals("TS1 run cases", 42, runCases.count { it.level == "TS1" })
        assertEquals("TS1 compile-error cases", 20, cases.count { it.level == "TS1" && it.kind == "compile-error" })
        assertEquals("TS2 run cases", 32, runCases.count { it.level == "TS2" })
        assertEquals("TS2 compile-error cases", 43, cases.count { it.level == "TS2" && it.kind == "compile-error" })
        assertEquals("TS4 run cases", 25, runCases.count { it.level == "TS4" })
        assertEquals("TS4 compile-error cases", 12, cases.count { it.level == "TS4" && it.kind == "compile-error" })
        assertEquals("unsupported cases", 25, cases.count { it.kind == "unsupported" })
    }

    @Test
    fun runCasesGiveTheRecordedOutputAndPassTheirChecks() {
        val failures = ArrayList<String>()
        for (case in runCases) {
            try {
                val trace = run(case)
                if (case.differential) assertEquals("stdout", case.stdout, trace.stdout)
                assertTraceIsWellFormed(trace)
                for (check in case.checks) {
                    try {
                        runCheck(trace, check)
                    } catch (e: AssertionError) {
                        failures.add("${case.id}: ${check.raw}\n    ${e.message}")
                    }
                }
            } catch (e: AssertionError) {
                failures.add("${case.id}: ${e.message}")
            }
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} failed:\n"))
    }

    @Test
    fun compileErrorAndUnsupportedCasesGiveTheirDiagnostics() {
        val failures = ArrayList<String>()
        for (case in cases.filter { it.kind != "run" }) {
            val diagnostics = runtime.check(case.source)
            val result = runtime.run(RunRequest(case.source))
            if (result !is RunResult.Rejected || result.diagnostics != diagnostics) {
                failures.add("${case.id}: run must be rejected with the diagnostics of check")
            }
            if (case.kind == "unsupported" && diagnostics.any { it.kind != DiagnosticKind.UNSUPPORTED }) {
                failures.add("${case.id}: UNSUPPORTED wins over everything, got $diagnostics")
            }
            for (check in case.checks) {
                try {
                    assertEquals("only diag checks here", "diag", check.name)
                    assertDiagnostic(diagnostics, check.expectation)
                } catch (e: AssertionError) {
                    failures.add("${case.id}: ${check.raw}\n    ${e.message}\n    got ${diagnostics.map { "${it.kind} ${it.code} line=${it.span.startLine} ${it.feature ?: ""}" }}")
                }
            }
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} failed:\n"))
    }

    /** The second opinion: Node.js and the TypeScript compiler must agree with the catalog and the interpreter. */
    @Test
    fun nodeAndTscAgreeWithTheCatalogAndWithTheInterpreter() {
        if (!NodeOracle.available) {
            println("SKIPPED: node or scripts/ts-tools/node_modules is missing; run `npm ci` in scripts/ts-tools")
            return
        }
        val answers = NodeOracle.ask(cases.associate { it.id to it.source })
        val failures = ArrayList<String>()
        for (case in cases) {
            val real = answers.getValue(case.id)
            when (case.kind) {
                "run" -> {
                    if (real.diagnostics.isNotEmpty()) failures.add("${case.id}: tsc rejects the program: ${real.diagnostics}")
                    if (!case.differential) continue
                    val trace = run(case)
                    if (real.stdout != case.stdout) failures.add("${case.id}: Node printed ${quote(real.stdout)}, the catalog says ${quote(case.stdout!!)}")
                    if (real.stdout != trace.stdout) failures.add("${case.id}: Node printed ${quote(real.stdout)}, the interpreter ${quote(trace.stdout)}")
                    val outcome = trace.outcome
                    val ours = (outcome as? Outcome.Uncaught)
                    if (real.errorName != ours?.typeName) failures.add("${case.id}: Node ended with ${real.errorName}, the interpreter with ${ours?.typeName}")
                    if (ours != null && real.errorMessage != ours.message) failures.add("${case.id}: Node's message is ${real.errorMessage}, the interpreter's ${ours.message}")
                }
                "compile-error" -> {
                    val diagnostics = runtime.check(case.source)
                    if (real.diagnostics.isEmpty()) failures.add("${case.id}: tsc finds nothing wrong, the catalog says it is an error")
                    val first = diagnostics.firstOrNull()
                    if (first == null) failures.add("${case.id}: the interpreter reports nothing")
                    else if (real.diagnostics.none {
                        // A missing or stray brace is shown on the brace itself, tsc says where the file ends: syntax errors agree on the code only.
                        "TS${it.code}" == first.code && (first.kind == DiagnosticKind.SYNTAX || it.line == first.span.startLine)
                    }) {
                        failures.add("${case.id}: the interpreter's first diagnostic is ${first.code} on line ${first.span.startLine}, tsc says ${real.diagnostics.map { "TS${it.code}@${it.line}" }}")
                    }
                }
            }
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} failed:\n"))
    }

    private fun run(case: CatalogCase): Trace = when (val result = runtime.run(RunRequest(case.source, CatalogParser.SPECIAL_LIMITS[case.id] ?: Limits()))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("was rejected: ${result.diagnostics}")
    }

    /** What section 9.2 asks of every run case. */
    private fun assertTraceIsWellFormed(trace: Trace) {
        assertTrue("a trace is never empty", trace.steps.isNotEmpty())
        var outLen = 0
        for ((i, step) in trace.steps.withIndex()) {
            assertEquals("steps[$i].index", i, step.index)
            assertTrue("step $i: narration is empty", step.narration.isNotBlank())
            assertTrue("step $i: narration has a line break: ${step.narration}", step.narration.none { it == '\n' || it == '\r' })
            assertTrue("step $i: narration is ${step.narration.length} characters: ${step.narration}", step.narration.length <= 110)
            assertTrue("step $i: outLen went down", step.outLen >= outLen)
            // Only the event loop between two tasks has an empty stack: after the script's last line, in a program with async code.
            val loopBetweenTasks = step.async != null && (step.async!!.phase != LoopPhase.RUN_SCRIPT || step.event is Event.End)
            assertTrue("step $i: a frame is shown", step.frames.isNotEmpty() || loopBetweenTasks)
            // A step about the event loop (an await that pauses, a promise that settles) is on its own line; the frame on top keeps its.
            if (step.async == null) assertEquals("step $i: the executing frame is on the step's line", step.line, step.frames.last().line)
            assertEquals("step $i: the event loop is shown on every step or on none", trace.steps[0].async == null, step.async == null)
            outLen = step.outLen
        }
        assertEquals("the last step has all the output", trace.stdout.length, trace.steps.last().outLen)
    }

    // ---- Checks (section 9.2) ----

    private fun runCheck(trace: Trace, check: CatalogCheck) {
        when (check.name) {
            "steps" -> assertEquals(check.expectation.toInt(), trace.steps.size)
            "count" -> assertEquals(check.expectation.toInt(), matching(trace, check).size)
            "events" -> assertEquals(check.expectation, matching(trace, check).joinToString(" | ") { it.event.brief(it.heap) })
            "var" -> {
                val step = hit(trace, check)
                val frame = frameOf(step, check)
                for (pair in check.expectation.split("; ")) {
                    val name = pair.substringBefore('=')
                    val variable = find(frame, name) ?: throw AssertionError("$name is not visible in ${frame.name} after step ${step.index}")
                    assertEquals(name, pair.substringAfter('='), variable.value.show(step.heap))
                }
            }
            "novar" -> {
                val step = hit(trace, check)
                assertEquals("${check.expectation} must not be visible after step ${step.index}", null, find(step.frames.last(), check.expectation))
            }
            "out" -> {
                val step = hit(trace, check)
                assertEquals(Json.decodeFromString(String.serializer(), check.expectation), trace.stdout.substring(0, step.outLen))
            }
            "loop" -> {
                val step = hit(trace, check)
                val loops = step.frames.last().loops
                for (pair in check.expectation.split("; ")) {
                    val line = pair.substringBefore(':').toInt()
                    val iteration = pair.substringAfter(':').toInt()
                    assertTrue(
                        "no loop of line $line in round $iteration after step ${step.index}, only $loops",
                        loops.any { it.loopLine == line && it.iteration == iteration },
                    )
                }
            }
            "depth" -> assertEquals(check.expectation.toInt(), hit(trace, check).frames.size)
            "max-depth" -> assertEquals(check.expectation.toInt(), trace.steps.maxOf { it.frames.size })
            "outcome" -> assertOutcome(trace.outcome, check.expectation)
            else -> fail("CatalogTest cannot run a '${check.name}' check yet")
        }
    }

    /** The steps that pass the `line=` and `event=` filters. */
    private fun matching(trace: Trace, check: CatalogCheck): List<Step> {
        val line = check.filters["line"]?.toInt()
        val event = check.filters["event"]
        return trace.steps.filter { step ->
            (line == null || step.line == line) && (event == null || step.event::class.simpleName == event)
        }
    }

    /** The N-th matching step, 1-based. */
    private fun hit(trace: Trace, check: CatalogCheck): Step {
        val steps = matching(trace, check)
        val n = check.filters["hit"]?.toInt() ?: 1
        if (n > steps.size) throw AssertionError("hit=$n, but only ${steps.size} steps match")
        return steps[n - 1]
    }

    private fun frameOf(step: Step, check: CatalogCheck): Frame {
        val name = check.filters["frame"] ?: return step.frames.last()
        return step.frames.lastOrNull { it.name == name } ?: throw AssertionError("no frame $name at step ${step.index}")
    }

    /** Innermost scope first, as JavaScript resolves a name. */
    private fun find(frame: Frame, name: String): Variable? {
        for (scope in frame.scopes.asReversed()) scope.variables.lastOrNull { it.name == name }?.let { return it }
        return null
    }

    private fun assertOutcome(outcome: Outcome, expectation: String) {
        val parts = expectation.split(" ", limit = 3)
        when (parts[0]) {
            "Normal" -> assertEquals(Outcome.Normal, outcome)
            "Uncaught" -> {
                assertTrue("expected Uncaught, got $outcome", outcome is Outcome.Uncaught)
                outcome as Outcome.Uncaught
                assertEquals(parts[1], outcome.typeName)
                if (parts.size > 2) assertEquals(Json.decodeFromString(String.serializer(), parts[2]), outcome.message)
            }
            "LimitHit" -> {
                assertTrue("expected LimitHit, got $outcome", outcome is Outcome.LimitHit)
                assertEquals(parts[1], (outcome as Outcome.LimitHit).limit.name)
            }
            else -> fail("unreadable outcome '$expectation'")
        }
    }

    /** `KIND CODE [line=N]` or `UNSUPPORTED "feature name"`. */
    private fun assertDiagnostic(diagnostics: List<Diagnostic>, expectation: String) {
        val feature = Regex("""UNSUPPORTED "(.+)"""").matchEntire(expectation)
        if (feature != null) {
            val name = feature.groupValues[1]
            val found = diagnostics.firstOrNull { it.kind == DiagnosticKind.UNSUPPORTED && it.feature == name }
                ?: throw AssertionError("no UNSUPPORTED \"$name\"")
            assertEquals("U", found.code)
            assertEquals("Not supported yet: $name.", found.message)
            return
        }
        val parts = expectation.split(" ")
        val line = parts.drop(2).singleOrNull()?.removePrefix("line=")?.toInt()
        assertTrue(
            "no such diagnostic",
            diagnostics.any { it.kind.name == parts[0] && it.code == parts[1] && (line == null || it.span.startLine == line) },
        )
    }

    private fun quote(text: String): String = Json.encodeToString(String.serializer(), text)
}
