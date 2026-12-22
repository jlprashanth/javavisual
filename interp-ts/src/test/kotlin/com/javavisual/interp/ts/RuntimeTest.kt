package com.javavisual.interp.ts

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.Event
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Limits
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.ScopeKind
import com.javavisual.trace.TokenKind
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.WriteMode
import com.javavisual.trace.show
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the interpreter promises beyond the catalog: the shape of the trace, the harness, the limits. */
class RuntimeTest {
    private val runtime = TsRuntime()

    private fun trace(source: String, limits: Limits = Limits(), inputs: Map<String, String> = emptyMap()): Trace =
        when (val r = runtime.run(RunRequest(source, limits, inputOverrides = inputs))) {
            is RunResult.Ran -> r.trace
            is RunResult.Rejected -> throw AssertionError("rejected: ${r.diagnostics}")
        }

    private fun rejected(source: String, inputs: Map<String, String> = emptyMap()): List<Diagnostic> =
        (runtime.run(RunRequest(source, inputOverrides = inputs)) as? RunResult.Rejected)?.diagnostics ?: throw AssertionError("ran")

    @Test
    fun theLanguageAndEditorProfile() {
        assertEquals(LanguageId.TYPESCRIPT, runtime.language)
        val p = runtime.editorProfile
        assertEquals("  ", p.indentUnit)
        assertTrue(p.starterFile.isNotBlank())
        assertEquals(null, runtime.check(p.starterFile).firstOrNull())
        assertEquals(1, p.snippetKeys.size)
    }

    @Test
    fun letAndConstAreUnsetUntilTheirLineAndVarIsUndefinedFromTheStart() {
        val t = trace("var v: number | undefined = 1;\nlet l: number = 2;\nconst c: number = 3;\n")
        val first = t.steps.first()
        val frame = first.frames.last()
        assertEquals("script", frame.name)
        val vars = frame.scopes.first().variables.associate { it.name to it.value }
        assertEquals(ScopeKind.MODULE, frame.scopes.first().kind)
        assertEquals(Value.Undefined, vars["v"])
        assertEquals(Value.Unset, vars["l"])
        assertEquals(Value.Unset, vars["c"])
        val last = t.steps.last().frames.last().scopes.first().variables.associate { it.name to it.value.show(t.steps.last().heap) }
        assertEquals(mapOf("v" to "1", "l" to "2", "c" to "3"), last)
    }

    @Test
    fun theTemporalDeadZoneEndsTheRunWithAReferenceError() {
        val t = trace("let k: number = 1;\nswitch (k) {\n  case 0:\n    let x: number | undefined = 1;\n    break;\n  case 1:\n    console.log(x);\n}\n")
        val outcome = t.outcome as Outcome.Uncaught
        assertEquals("ReferenceError", outcome.typeName)
        assertEquals("Cannot access 'x' before initialization", outcome.message)
        assertTrue(t.steps.last().event is Event.Unwind)
        assertTrue(t.steps.any { it.event is Event.Throw })
    }

    @Test
    fun aBlockHasItsOwnScopeThatLeavesWithIt() {
        val t = trace("let a: number = 1;\n{\n  let b: number = 2;\n  console.log(b);\n}\nconsole.log(a);\n")
        val inside = t.steps.first { it.line == 4 }.frames.last().scopes
        assertEquals(2, inside.size)
        assertEquals(ScopeKind.BLOCK, inside.last().kind)
        val after = t.steps.first { it.line == 6 }.frames.last().scopes
        assertEquals(1, after.size)
    }

    @Test
    fun narrationAlwaysFitsAndNamesWhatHappens() {
        val t = trace("let n: number = 5;\nwhile (n > 3) {\n  n--;\n}\nconsole.log(n === 3 ? \"three\" : \"other\");\n")
        for (s in t.steps) assertTrue(s.narration, s.narration.isNotBlank() && s.narration.length <= 110 && '\n' !in s.narration)
        assertEquals("three\n", t.stdout)
    }

    @Test
    fun stepLimitOutputLimitAndTextLimitEndTheRunWithoutAnError() {
        val steps = trace("let i: number = 0;\nwhile (true) {\n  i++;\n}\n", Limits(maxSteps = 50))
        assertEquals("STEPS", (steps.outcome as Outcome.LimitHit).limit.name)
        assertTrue(steps.steps.size <= 52)
        val out = trace("while (true) {\n  console.log(\"0123456789\");\n}\n", Limits(maxOutputChars = 100))
        assertEquals("OUTPUT", (out.outcome as Outcome.LimitHit).limit.name)
        val text = trace("let s: string = \"ab\";\nwhile (true) {\n  s = s + s;\n}\n", Limits(maxTextChars = 1000))
        assertEquals("TEXT", (text.outcome as Outcome.LimitHit).limit.name)
    }

    @Test
    fun anInfiniteLoopWithNoStepsPerRoundStillStops() {
        val t = trace("for (;;) {}\n", Limits(maxSteps = 100))
        assertTrue(t.outcome is Outcome.LimitHit)
    }

    @Test
    fun aDeepExpressionDoesNotOverflowTheStack() {
        val source = "let a: number = 1;\nconsole.log(" + "(".repeat(300) + "a" + " + 1)".repeat(300) + ");\n"
        assertEquals("301\n", trace(source).stdout)
    }

    @Test
    fun checkAndRunAgreeAndNeverThrow() {
        for (source in listOf("", "   ", "let", "let x = ;", "}", "\"", "`${'$'}{", "/" + "*", "let x: number = 1;;;", "\u0000", "console.log(", "let ñ = 1;")) {
            val diagnostics = runtime.check(source)
            val result = runtime.run(RunRequest(source))
            if (result is RunResult.Rejected) assertEquals(source, diagnostics, result.diagnostics) else assertEquals(source, emptyList<Diagnostic>(), diagnostics)
        }
    }

    @Test
    fun anEmptyProgramRuns() {
        val t = trace("")
        assertEquals("", t.stdout)
        assertEquals(Outcome.Normal, t.outcome)
        assertTrue(t.steps.isNotEmpty())
    }

    @Test
    fun unsupportedFeaturesWinOverMistakes() {
        val d = rejected("let a: number = \"x\";\nenum E {}\n")
        assertTrue(d.all { it.kind == DiagnosticKind.UNSUPPORTED })
        assertEquals("Not supported yet: enums.", d.first().message)
        assertEquals("U", d.first().code)
    }

    @Test
    fun unmodelledMembersAreNotSupportedNotMistakes() {
        assertEquals("String.localeCompare", rejected("let a = \"x\".localeCompare(\"y\");").first().feature)
        assertEquals("TS2339", rejected("let s: string = \"x\";\nconsole.log(s.nonsense);").first().code)
    }

    @Test
    fun assemblePlacesCodeByMode() {
        val body = runtime.assemble(WriteMode.BODY, code = listOf("console.log(a);"), given = listOf("let a: number = 1;"))
        assertEquals("let a: number = 1;\nconsole.log(a);\n", body.source)
        assertEquals(2, body.editableFromLine)
        assertEquals(1, body.editableLineCount)
        val fn = runtime.assemble(WriteMode.FUNCTIONS, code = listOf("let x: number = 1;"), driver = listOf("console.log(x);"))
        assertEquals("let x: number = 1;\n\nconsole.log(x);\n", fn.source)
        assertEquals(1, fn.editableFromLine)
        val file = runtime.assemble(WriteMode.FILE, code = listOf("let x: number = 1;", "console.log(x);"))
        assertEquals("let x: number = 1;\nconsole.log(x);\n", file.source)
        assertEquals(0, file.indent)
    }

    @Test
    fun inputOverridesReplaceTheFirstDeclarationWithThatName() {
        val source = "let n: number = 1;\nlet m: number = 2;\nconsole.log(n, m);\n"
        assertEquals("7 2\n", trace(source, inputs = mapOf("n" to "7")).stdout)
        assertEquals("1 2\n", trace(source).stdout)
        val missing = rejected(source, mapOf("nothere" to "1"))
        assertEquals("H001", missing.first().code)
    }

    @Test
    fun tokenizeColoursEveryKindAndNeverThrows() {
        val source = "// note\nlet s: string = \"a\" + `b${'$'}{1}`; /* c */ const n = 0x1f; if (s) { }\n"
        val tokens = runtime.tokenize(source)
        val kinds = tokens.map { it.kind }.toSet()
        assertTrue(TokenKind.COMMENT in kinds && TokenKind.KEYWORD in kinds && TokenKind.STRING in kinds && TokenKind.NUMBER in kinds)
        for (t in tokens) assertTrue(t.start in 0..t.end && t.end <= source.length)
        assertNotNull(runtime.tokenize("\"unclosed"))
        assertNotNull(runtime.tokenize("`${'$'}{"))
        assertNotNull(runtime.tokenize("@#\u0001"))
    }

    @Test
    fun theLineOfEveryStepIsAWholeLineOfTheSource() {
        val source = "let a: number = 1;\nif (a > 0) {\n  a = 2;\n}\nconsole.log(a);\n"
        val t = trace(source)
        val lines = source.lines().size
        for (s in t.steps) assertTrue(s.line in 1..lines)
        assertFalse(t.steps.any { it.async != null })
    }

    @Test
    fun aReturnBeforeAFinallyDoesNotSayTheFrameIsRemoved() {
        val told = trace("function f(): number {\n  try {\n    return 1;\n  } finally {\n    console.log(\"f\");\n  }\n}\nfunction g(): number {\n  return 2;\n}\nconsole.log(f() + g());\n")
            .steps.filter { it.event is Event.Return }.map { it.narration }
        assertEquals("f returns 1 to script. finally runs first.", told[0])
        assertEquals("g returns 2 to script. Its frame is removed.", told[1])
    }
}
