package com.javavisual.interp.java

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Frame
import com.javavisual.trace.HashObj
import com.javavisual.trace.Limits
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Step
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
    private val runtime = JavaRuntime()
    private val cases = CatalogParser.all.filter { it.level in CatalogParser.IMPLEMENTED_LEVELS || it.level == "ALL" }
    private val runCases = cases.filter { it.kind == "run" }

    @Test
    fun theImplementedLevelsHaveCases() {
        assertEquals("J1a run cases (section 9.3)", 22, runCases.count { it.level == "J1a" })
        assertEquals("J1a compile-error cases", 15, cases.count { it.level == "J1a" && it.kind == "compile-error" })
        assertEquals("J2 run cases", 22, runCases.count { it.level == "J2" })
        assertEquals("J2 compile-error cases", 4, cases.count { it.level == "J2" && it.kind == "compile-error" })
        assertEquals("J5 run cases", 16, runCases.count { it.level == "J5" })
        assertEquals("J5 compile-error cases", 6, cases.count { it.level == "J5" && it.kind == "compile-error" })
        assertEquals("J7 run cases", 9, runCases.count { it.level == "J7" })
        assertEquals("J7 compile-error cases", 1, cases.count { it.level == "J7" && it.kind == "compile-error" })
        assertEquals("J8a run cases", 6, runCases.count { it.level == "J8a" })
        assertEquals("J8a compile-error cases", 1, cases.count { it.level == "J8a" && it.kind == "compile-error" })
        assertEquals("J8b run cases", 6, runCases.count { it.level == "J8b" })
        assertEquals("J8b compile-error cases", 1, cases.count { it.level == "J8b" && it.kind == "compile-error" })
        assertEquals("J9a run cases", 7, runCases.count { it.level == "J9a" })
        assertEquals("J9b run cases", 5, runCases.count { it.level == "J9b" })
        assertEquals("J10 run cases", 10, runCases.count { it.level == "J10" })
        assertEquals("J10 compile-error cases", 1, cases.count { it.level == "J10" && it.kind == "compile-error" })
        assertEquals("J11a run cases", 3, runCases.count { it.level == "J11a" })
        assertEquals("J11a compile-error cases", 1, cases.count { it.level == "J11a" && it.kind == "compile-error" })
        assertEquals("unsupported cases", 15, cases.count { it.kind == "unsupported" })
    }

    @Test
    fun runCasesGiveTheRecordedOutputAndPassTheirChecks() {
        val failures = ArrayList<String>()
        for (case in runCases) {
            try {
                val trace = run(case)
                assertEquals("stdout", case.stdout, trace.stdout)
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

    /** The second opinion: the JDK on this machine must agree with what the catalog recorded. */
    @Test
    fun realJavaAgreesWithTheCatalogAndWithTheInterpreter() {
        val failures = ArrayList<String>()
        for (case in runCases.filter { it.differential }) {
            val real = DifferentialRunner.run(case.source)
            val trace = run(case)
            if (real.stdout != case.stdout) failures.add("${case.id}: the JDK printed ${quote(real.stdout)}, the catalog says ${quote(case.stdout!!)}")
            val outcome = trace.outcome
            val ours = (outcome as? Outcome.Uncaught)?.typeName
            if (!DifferentialRunner.sameOutput(real, trace.stdout, ours)) failures.add("${case.id}: the JDK printed ${quote(real.stdout)}, the interpreter ${quote(trace.stdout)}")
            if (real.exceptionType != ours) failures.add("${case.id}: the JDK ended with ${real.exceptionType}, the interpreter with $ours")
            // Messages of these two are our own (section 7); a stack overflow has none in the JDK and is compared as V13 does.
            if (outcome is Outcome.Uncaught && ours != "NullPointerException" && ours != "ClassCastException" &&
                ours != DifferentialRunner.STACK_OVERFLOW && real.exceptionMessage != outcome.message
            ) {
                failures.add("${case.id}: the JDK's message is ${real.exceptionMessage}, the interpreter's ${outcome.message}")
            }
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n", prefix = "${failures.size} failed:\n"))
    }

    private fun run(case: CatalogCase): Trace = when (val result = runtime.run(RunRequest(case.source, CatalogParser.SPECIAL_LIMITS[case.id] ?: Limits()))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("was rejected: ${result.diagnostics}")
    }

    /** The table the variable [name] refers to after [step]. */
    private fun hashTable(step: Step, check: CatalogCheck, name: String): HashObj {
        val variable = find(frameOf(step, check), name) ?: throw AssertionError("$name is not visible after step ${step.index}")
        val ref = variable.value as? Value.Ref ?: throw AssertionError("$name is not a reference after step ${step.index}")
        return step.heap[ref.id] as? HashObj ?: throw AssertionError("$name is not a hash table after step ${step.index}")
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
            assertTrue("step $i: a frame is shown", step.frames.isNotEmpty())
            assertEquals("step $i: the executing frame is on the step's line", step.line, step.frames.last().line)
            assertEquals("step $i: Java never fills async", null, step.async)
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
            "static" -> {
                val step = hit(trace, check)
                val name = check.expectation.substringBefore('=')
                val variable = step.statics.flatMap { it.variables }.firstOrNull { it.name == name }
                    ?: throw AssertionError("no static field $name after step ${step.index}")
                assertEquals(name, check.expectation.substringAfter('='), variable.value.show(step.heap))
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
            "alias" -> {
                val step = hit(trace, check)
                val same = "==" in check.expectation
                val (left, right) = check.expectation.split(if (same) "==" else "!=").map { it.trim() }
                fun heapIdOf(name: String): Any? {
                    val frame = if ('.' in name) {
                        step.frames.lastOrNull { it.name == name.substringBefore('.') } ?: throw AssertionError("no frame ${name.substringBefore('.')}")
                    } else {
                        frameOf(step, check)
                    }
                    val variable = find(frame, name.substringAfter('.')) ?: throw AssertionError("$name is not visible after step ${step.index}")
                    val value = variable.value as? Value.Ref ?: throw AssertionError("$name is not a reference after step ${step.index}")
                    return value.id
                }
                val a = heapIdOf(left)
                val b = heapIdOf(right)
                if (same) assertEquals("$left and $right must be the same object", a, b)
                else assertNotEquals("$left and $right must be different objects", a, b)
            }
            "bucketcount" -> {
                val step = hit(trace, check)
                val table = hashTable(step, check, check.expectation.substringBefore('='))
                assertEquals(check.expectation, check.expectation.substringBefore('=') + "=" + table.buckets.size)
            }
            "chain" -> {
                val step = hit(trace, check)
                val name = check.expectation.substringBefore('[')
                val bucket = check.expectation.substringAfter('[').substringBefore(']').toInt()
                val table = hashTable(step, check, name)
                assertEquals(check.expectation.substringAfter('=').toInt(), table.buckets[bucket].size)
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

    /** Innermost scope first, as Java resolves a name. */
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
