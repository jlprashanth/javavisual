package com.javavisual.interp.ts

import com.javavisual.interp.ts.feature.FeatureScanner
import com.javavisual.interp.ts.lex.Lexer
import com.javavisual.interp.ts.lex.TokType
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lexing, parsing and the feature scan, seen through what a program prints or what the learner is told. */
class FrontEndTest {
    private val runtime = TsRuntime()

    private fun out(source: String): String = when (val r = runtime.run(RunRequest(source))) {
        is RunResult.Ran -> r.trace.stdout
        is RunResult.Rejected -> throw AssertionError("rejected: ${r.diagnostics.map { it.code + " " + it.message }}")
    }

    private fun codes(source: String): List<String> = runtime.check(source).map { it.code }

    @Test
    fun numberLiteralsInEveryForm() {
        assertEquals("255 255 255 5 1000000 0.5 5 100 0.001\n", out("console.log(0xff, 0b11111111, 0o377, 5., 1_000_000, .5, 5.0, 1e2, 1E-3);\n"))
    }

    @Test
    fun stringEscapes() {
        assertEquals("a\tb\n'q' \"d\" \\ A é 😀\n", out("console.log(\"a\\tb\\n'q' \\\"d\\\" \\\\ \\x41 \\u00e9 \\u{1F600}\");\n"))
    }

    @Test
    fun nestedTemplateLiterals() {
        assertEquals("a1b2c\n", out("let n: number = 1;\nconsole.log(`a\${n}b\${`\${n + 1}c`}`);\n"))
    }

    @Test
    fun automaticSemicolonInsertionFollowsTheRulesOfJavaScript() {
        assertEquals("1\n2\n", out("let a: number = 1\nlet b: number = 2\nconsole.log(a)\nconsole.log(b)\n"))
        // A line that starts with an operator continues the line before it.
        assertEquals("3\n", out("let a: number = 1\n  + 2\nconsole.log(a)\n"))
        // ++ on the next line belongs to the next statement.
        assertEquals("2 2\n", out("let a: number = 1\nlet b: number = 1\na\n++b\nconsole.log(a + 1, b)\n"))
    }

    @Test
    fun precedenceAndAssociativity() {
        assertEquals("14 20 3 9 512 true 1\n", out("console.log(2 + 3 * 4, (2 + 3) * 4, 10 - 4 - 3, 10 - (4 - 3), 2 ** 3 ** 2, 1 + 1 === 2 && 3 > 2, 1 < 2 ? 1 : 0);\n"))
        assertEquals("-8\n", out("console.log(-(2 ** 3));\n"))
        assertEquals("TS17006", codes("console.log(-2 ** 3);\n").first())
    }

    @Test
    fun commentsEverywhere() {
        assertEquals("1\n", out("// one\nlet /* two */ a: number /* three */ = 1; // four\n/* five\nsix */ console.log(a);\n"))
    }

    @Test
    fun theFeatureScanNamesEachFeatureOnceAndAtMostFive() {
        val features = runtime.check("function f() {}\nfunction g() {}\nclass A {}\nenum E {}\ninterface I {}\ntype T = number;\nlet a = [1];\n").mapNotNull { it.feature }
        assertEquals(features.distinct(), features)
        assertTrue(features.size <= 5)
        assertTrue("functions" in features)
    }

    @Test
    fun theLexerSeparatesTemplatePartsAndRegexFromDivision() {
        val kinds = Lexer("let t = `a\${'$'}{1}b`; let d = 4 / 2 / 1;").lex().map { it.type }
        assertTrue(kinds.none { it == TokType.REGEX })
        assertEquals("2\n", out("console.log(4 / 2 / 1);\n"))
    }

    /** Our first syntax error is one of the codes the TypeScript compiler gives (the line may differ for a missing brace). */
    @Test
    fun syntaxErrorsCarryTheCodeOfTsc() {
        if (!NodeOracle.available) return
        val programs = listOf(
            "let x: number = 1 +;\n", "let x = ;\n", "let s: string = \"abc;\n", "let r: string = `abc;\n", "if (true) {\n", "let 5x = 1;\n",
            "let x: number = (1;\n", "console.log(1))\n", "const = 3;\n", "let a: number = 1 2;\n", "while true {}\n", "for (let i = 0; i < 3) {}\n", "}\n",
        ).withIndex().associate { "syn-${it.index}" to it.value }
        val answers = NodeOracle.ask(programs)
        val failures = programs.filter { (id, source) ->
            answers.getValue(id).diagnostics.ifEmpty { return@filter true }
            answers.getValue(id).diagnostics.none { "TS${it.code}" == runtime.check(source).firstOrNull()?.code }
        }.map { (id, source) -> "$id: ours ${runtime.check(source).map { it.code }}, tsc ${answers.getValue(id).diagnostics.map { it.code }}: $source" }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun uncaughtErrorsKeepTheirTypeAndMessage() {
        val r = runtime.run(RunRequest("throw new TypeError(\"nope\");\n")) as RunResult.Ran
        val o = r.trace.outcome as Outcome.Uncaught
        assertEquals("TypeError", o.typeName)
        assertEquals("nope", o.message)
    }
}
