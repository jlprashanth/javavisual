package com.javavisual.interp.java

import com.javavisual.interp.java.ast.CompilationUnit
import com.javavisual.interp.java.ast.Expr
import com.javavisual.interp.java.ast.LiteralKind
import com.javavisual.interp.java.ast.Stmt
import com.javavisual.interp.java.lex.Lexer
import com.javavisual.interp.java.parse.ParseResult
import com.javavisual.interp.java.parse.Parser
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Span
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ParserTest {
    private val runtime = JavaRuntime()

    /** The five catalog cases that are syntax errors; every other J1a and J2 program must parse. */
    private val syntaxErrorCases = setOf("TC-E01", "TC-E02", "TC-E03", "TC-E04", "TC-E05")

    private fun parse(source: String): ParseResult = Parser(Lexer(source).lex()).parse()

    private fun parseOk(source: String): CompilationUnit = when (val result = parse(source)) {
        is ParseResult.Ok -> result.unit
        is ParseResult.Failed -> throw AssertionError("Did not parse: ${result.error.diagnostic}\n$source")
    }

    private fun wrap(body: String): String =
        "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"

    /** The statements of `main` for the given body, printed. */
    private fun body(code: String): List<String> =
        parseOk(wrap(code)).classes.single().methods.single().body.statements.map { AstDump.stmt(it) }

    private fun expr(code: String): String {
        val decl = parseOk(wrap("int v = $code;")).classes.single().methods.single().body.statements.single() as Stmt.LocalVar
        return AstDump.expr(decl.declarators.single().init!!)
    }

    /** The one diagnostic `check` gives for [source], which must be a syntax error. */
    private fun syntaxError(source: String): Diagnostic {
        val diagnostics = runtime.check(source)
        assertEquals("exactly one diagnostic for:\n$source\n$diagnostics", 1, diagnostics.size)
        assertEquals("${diagnostics[0]} for:\n$source", DiagnosticKind.SYNTAX, diagnostics[0].kind)
        return diagnostics[0]
    }

    // ---- The catalog ----

    @Test
    fun everyJ1aAndJ2CatalogProgramParses() {
        val cases = (CatalogParser.ofFile("J1a") + CatalogParser.ofFile("J2")).filter { it.id !in syntaxErrorCases }
        assertTrue("found the catalog", cases.size > 50)
        for (case in cases) {
            val result = parse(case.source)
            if (result is ParseResult.Failed) fail("${case.id} did not parse: ${result.error.diagnostic}")
        }
    }

    @Test
    fun catalogSyntaxErrorCasesGiveTheirDiagnostic() {
        for (id in syntaxErrorCases) {
            val case = CatalogParser.byId(id)
            val diagnostic = syntaxError(case.source)
            for (check in case.checks) {
                assertEquals("$id: only diag checks", "diag", check.name)
                val parts = check.expectation.split(" ")
                assertEquals("$id: kind", parts[0], diagnostic.kind.name)
                assertEquals("$id: code", parts[1], diagnostic.code)
                parts.drop(2).forEach { part ->
                    assertTrue("$id: unknown expectation $part", part.startsWith("line="))
                    assertEquals("$id: line", part.removePrefix("line=").toInt(), diagnostic.span.startLine)
                }
            }
        }
    }

    @Test
    fun j1aAndJ2RunProgramsHaveNoProblems() {
        val cases = (CatalogParser.ofFile("J1a") + CatalogParser.ofFile("J2")).filter { it.kind == "run" }
        assertEquals(44, cases.size)
        for (case in cases) {
            assertEquals("${case.id}", emptyList<Diagnostic>(), runtime.check(case.source))
        }
    }

    @Test
    fun runExecutesACleanProgramAndRejectsABrokenOne() {
        val clean = runtime.run(RunRequest(CatalogParser.byId("TC-A01").source))
        assertTrue(clean is RunResult.Ran)

        val broken = runtime.run(RunRequest(CatalogParser.byId("TC-E01").source)) as RunResult.Rejected
        assertEquals("S001", broken.diagnostics.single().code)
    }

    // ---- Messages of the syntax codes ----

    @Test
    fun missingSemicolonPointsAtTheEndOfTheStatement() {
        val d = syntaxError(CatalogParser.byId("TC-E01").source)
        assertEquals("Missing ';' at the end of this statement.", d.message)
        assertNull(d.hint)
        // Just after `int x = 5` on line 3, not at `System` on line 4.
        assertEquals(Span(3, 18, 3, 19), d.span)
    }

    @Test
    fun missingSemicolonInOtherPlaces() {
        assertEquals("S001", syntaxError(wrap("int x = 5;\nx++\nx--;")).code)
        assertEquals("S001", syntaxError(wrap("System.out.println(1)")).code)
        // Loops are not runnable yet, so this one is asked of the parser directly.
        val doWhile = parse(wrap("int i = 0;\ndo { i++; } while (i < 3)")) as ParseResult.Failed
        assertEquals("S001", doWhile.error.diagnostic.code)
        assertEquals("S001", syntaxError(wrap("switch (1) { case 1: break }")).code)
        assertEquals(4, syntaxError(wrap("int x = 5;\nx = 6\n")).span.startLine)
    }

    @Test
    fun unclosedBraceBlamesTheBlockThatWasLeftOpen() {
        val d = syntaxError(CatalogParser.byId("TC-E02").source)
        assertEquals("A '{' is never closed.", d.message)
        // The `if` block on line 4: its `}` sits at the indentation of `main`, so it closed the wrong block.
        assertEquals(4, d.span.startLine)

        val oneLine = syntaxError("public class Main { public static void main(String[] args) { int x = 1; }")
        assertEquals("S002", oneLine.code)
        assertEquals("A '{' is never closed.", oneLine.message)
    }

    @Test
    fun extraClosingBrace() {
        val source = """
            public class Main {
                public static void main(String[] args) {
                    int x = 5;
                    }
                    System.out.println(x);
                }
            }
        """.trimIndent() + "\n"
        val d = syntaxError(source)
        assertEquals("S002", d.code)
        assertEquals("This '}' has no matching '{'.", d.message)
        assertEquals(4, d.span.startLine)

        val atEnd = syntaxError(wrap("int x = 1;") + "}\n")
        assertEquals("This '}' has no matching '{'.", atEnd.message)
        assertEquals(6, atEnd.span.startLine)
    }

    @Test
    fun anEarlierErrorWinsOverAnUnbalancedBrace() {
        val d = syntaxError("public class Main {\n    public static void main(String[] args) {\n        int x = 5\n        if (x > 3) {\n    }\n}\n")
        assertEquals("S001", d.code)
        assertEquals(3, d.span.startLine)
    }

    @Test
    fun unexpectedTokenSaysWhatWasFoundAndExpected() {
        val d = syntaxError(CatalogParser.byId("TC-E05").source)
        assertEquals("Java did not expect 'x' here.", d.message)
        assertEquals("Expected '('.", d.hint)
        assertEquals(Span(4, 12, 4, 13), d.span)

        val noValue = syntaxError(wrap("int x = ;"))
        assertEquals("Java did not expect ';' here.", noValue.message)
        assertEquals("Expected a value.", noValue.hint)

        val strayElse = syntaxError(wrap("else { }"))
        assertEquals("Java did not expect 'else' here.", strayElse.message)
        assertEquals("Expected a statement.", strayElse.hint)

        val notAStatement = syntaxError(wrap("int x = 1;\nx + 1;"))
        assertEquals("S003", notAStatement.code)
        assertEquals("Expected a statement.", notAStatement.hint)
        assertEquals(4, notAStatement.span.startLine)
    }

    @Test
    fun unclosedTextAndBadChar() {
        val text = syntaxError(CatalogParser.byId("TC-E03").source)
        assertEquals("This text is missing its closing \".", text.message)
        assertEquals(Span(3, 20, 3, 25), text.span)

        val char = syntaxError(CatalogParser.byId("TC-E04").source)
        assertEquals("A char holds exactly one character.", char.message)
        assertEquals("Use double quotes for text.", char.hint)
        assertEquals(Span(3, 18, 3, 22), char.span)
    }

    @Test
    fun strangeInputGivesADiagnosticAndNeverThrows() {
        val inputs = listOf(
            "", " ", "}", "{", "((((", "class", "public class", "public class Main", "public class Main {",
            "int x = 5;", "public class Main { int }", "public class Main { void main( }", "\"", "'", "/*",
            "public class Main { public static void main(String[] args) { if } }", "#", "import;", "import java.util.*",
            "(".repeat(20_000), "public class Main { public static void main(String[] args) { int x = " + "(".repeat(20_000) + "; } }",
        )
        for (input in inputs) {
            val diagnostics = runtime.check(input)
            assertEquals(input.take(40), 1, diagnostics.size)
            assertEquals(input.take(40), DiagnosticKind.SYNTAX, diagnostics[0].kind)
            assertTrue(input.take(40), diagnostics[0].span.startLine >= 1 && diagnostics[0].message.endsWith("."))
            assertTrue(runtime.run(RunRequest(input)) is RunResult.Rejected)
        }
    }

    @Test
    fun anEmptyFileSaysAClassIsExpected() {
        val d = syntaxError("")
        assertEquals("Java did not expect the end of the file here.", d.message)
        assertEquals("Expected 'class'.", d.hint)
    }

    // ---- Program shape ----

    @Test
    fun importsAreAcceptedAndKept() {
        val unit = parseOk("import java.util.*;\nimport java.util.ArrayList;\n" + wrap(""))
        assertEquals(listOf("java.util", "java.util.ArrayList"), unit.imports.map { it.name })
        assertEquals(listOf(true, false), unit.imports.map { it.onDemand })
    }

    @Test
    fun classAndMainAreRecorded() {
        val unit = parseOk(wrap("int x = 1;"))
        val cls = unit.classes.single()
        assertEquals("Main", cls.name)
        assertEquals(setOf("public"), cls.modifiers)
        val main = cls.methods.single()
        assertEquals("main", main.name)
        assertEquals(setOf("public", "static"), main.modifiers)
        assertEquals("void", main.returnType.name)
        assertEquals("String", main.params.single().type.name)
        assertEquals(1, main.params.single().type.dims)
        assertEquals("args", main.params.single().name)
        assertEquals(Span(1, 1, 5, 2), unit.span)
        assertEquals(Span(2, 24, 2, 28), main.nameSpan)
    }

    @Test
    fun theOldArrayParameterFormIsTheSame() {
        val main = parseOk("public class Main { public static void main(String args[]) { } }").classes.single().methods.single()
        assertEquals(1, main.params.single().type.dims)
    }

    @Test
    fun commentsAreSkipped() {
        assertEquals(listOf("int x = 1;", "(x++);"), body("// first\nint x = /* inline */ 1;\n/* block\n comment */ x++; // trailing"))
    }

    // ---- Expressions ----

    @Test
    fun precedenceOfArithmetic() {
        assertEquals("(2 + (3 * 4))", expr("2 + 3 * 4"))
        assertEquals("([(2 + 3)] * 4)", expr("(2 + 3) * 4"))
        assertEquals("((10 - 4) - 3)", expr("10 - 4 - 3"))
        assertEquals("((2 / 3) * 3)", expr("2 / 3 * 3"))
        assertEquals("((a % b) + (c / d))", expr("a % b + c / d"))
    }

    @Test
    fun precedenceOfComparisonAndLogic() {
        assertEquals("(t || (f && f))", expr("t || f && f"))
        assertEquals("(((5 > 3) == true) && [((a != b) || c)])", expr("5 > 3 == true && (a != b || c)"))
        assertEquals("((!t) == f)", expr("!t == f"))
        assertEquals("((a & b) | c)", expr("a & b | c"))
        assertEquals("((a | (b ^ (c & d))) || e)", expr("a | b ^ c & d || e"))
        assertEquals("((1 << 3) < (x >>> 2))", expr("1 << 3 < x >>> 2"))
        assertEquals("((a + b) << (c - d))", expr("a + b << c - d"))
        assertEquals("((i != 0) && ((10 / i) > 1))", expr("i != 0 && 10 / i > 1"))
    }

    @Test
    fun unaryAndIncrement() {
        assertEquals("((-7) / 2)", expr("-7 / 2"))
        assertEquals("(-(-x))", expr("- -x"))
        assertEquals("(~5)", expr("~5"))
        assertEquals("((i++) + (++i))", expr("i++ + ++i"))
        assertEquals("(k * (k++))", expr("k * k++"))
        assertEquals("((i--) - (--i))", expr("i-- - --i"))
        assertEquals("(!(!ok))", expr("!!ok"))
    }

    @Test
    fun ternaryIsRightAssociative() {
        assertEquals("((n < 5) ? \"small\" : ((n < 10) ? \"medium\" : \"large\"))", expr("n < 5 ? \"small\" : n < 10 ? \"medium\" : \"large\""))
        assertEquals("(a ? (b ? 1 : 2) : 3)", expr("a ? b ? 1 : 2 : 3"))
        assertEquals("((n < 0) ? (-n) : n)", expr("n < 0 ? -n : n"))
    }

    @Test
    fun assignmentIsRightAssociativeAndLowest() {
        assertEquals(listOf("(a = (b = (c + 1)));"), body("a = b = c + 1;"))
        assertEquals(listOf("(x *= (2 + 3));"), body("x *= 2 + 3;"))
        assertEquals(listOf("(i = (i++));"), body("i = i++;"))
        assertEquals("(i + ([(i = 5)] * i))", expr("i + (i = 5) * i"))
        for (op in listOf("=", "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<=", ">>=", ">>>=")) {
            assertEquals(listOf("(x $op 1);"), body("x $op 1;"))
        }
    }

    @Test
    fun castsBindTighterThanArithmetic() {
        assertEquals("(<long>a * b)", expr("(long) a * b"))
        assertEquals("<double>[(a / b)]", expr("(double) (a / b)"))
        assertEquals("<char>[('a' + 25)]", expr("(char) ('a' + 25)"))
        assertEquals("(<int>3.99 + <int>(-3.99))", expr("(int) 3.99 + (int) -3.99"))
        assertEquals("<String>x", expr("(String) x"))
        // A parenthesized name followed by an operator is not a cast.
        assertEquals("([a] + b)", expr("(a) + b"))
        assertEquals("([a] - b)", expr("(a) - b"))
    }

    @Test
    fun literals() {
        val statements = parseOk(wrap("long a = 100000L; double b = 1e7; char c = '\\n'; String s = \"a\\tb\"; boolean t = true; String n = null; int big = 3000000000;"))
            .classes.single().methods.single().body.statements
        val literals = statements.map { ((it as Stmt.LocalVar).declarators.single().init as Expr.Literal) }
        assertEquals(
            listOf(LiteralKind.LONG, LiteralKind.DOUBLE, LiteralKind.CHAR, LiteralKind.STRING, LiteralKind.BOOLEAN, LiteralKind.NULL, LiteralKind.INT),
            literals.map { it.kind },
        )
        assertEquals("100000L", literals[0].text)
        assertEquals("\n", literals[2].value)
        assertEquals("a\tb", literals[3].value)
        assertEquals("3000000000", literals[6].text)
    }

    @Test
    fun callsAndMemberAccess() {
        assertEquals(listOf("System.out.println(((\"i=\" + i) + 1), x);"), body("System.out.println(\"i=\" + i + 1, x);"))
        assertEquals(listOf("System.out.println();"), body("System.out.println();"))
        assertEquals("s.codePointAt(0)", expr("s.codePointAt(0)"))
        assertEquals("(a.b.c + f(1, g()))", expr("a.b.c + f(1, g())"))
    }

    // ---- Statements ----

    @Test
    fun declarations() {
        assertEquals(listOf("int a = 7, b = 2;", "int y;", "final int LIMIT = 10;", "String s = \"n=\";", "Strng t = \"a\";"),
            body("int a = 7, b = 2; int y; final int LIMIT = 10; String s = \"n=\"; Strng t = \"a\";"))
    }

    @Test
    fun aDanglingElseBelongsToTheNearestIf() {
        assertEquals(listOf("if (a > 10) if (b > 0) p(); else q();"), body("if (a > 10)\n if (b > 0)\n p();\n else\n q();"))
        assertEquals(listOf("if a { } else if b { } else { }"), body("if (a) { } else if (b) { } else { }"))
    }

    @Test
    fun withoutBracesAnIfControlsOneStatement() {
        assertEquals(listOf("if (x > 5) p();", "q();"), body("if (x > 5)\n p();\n q();"))
    }

    @Test
    fun switchGroupsKeepLabelsAndFallthrough() {
        assertEquals(
            listOf("switch n { case 1: p(); case 2: case 3: q(); break; default: r(); case 4: s(); }"),
            body("switch (n) { case 1: p(); case 2: case 3: q(); break; default: r(); case 4: s(); }"),
        )
        assertEquals(listOf("switch c { case 'A': case \"go\": }"), body("switch (c) { case 'A': case \"go\": }"))
        assertEquals(listOf("switch n { case 1: case 2: p(); }"), body("switch (n) { case 1, 2: p(); }"))
        assertEquals(listOf("switch n { }"), body("switch (n) { }"))
    }

    @Test
    fun loops() {
        assertEquals(listOf("while (i <= 4) { (i++); }"), body("while (i <= 4) { i++; }"))
        assertEquals(listOf("do { (n++); } while (n < 5);"), body("do { n++; } while (n < 5);"))
        assertEquals(listOf("for (int i = 1; (i <= 3); (i++)) { p(i); }"), body("for (int i = 1; i <= 3; i++) { p(i); }"))
        assertEquals(
            listOf("for (int i = 0, j = 10; (i < j); (i += 3), (j -= 3)) { }"),
            body("for (int i = 0, j = 10; i < j; i += 3, j -= 3) { }"),
        )
        assertEquals(listOf("for ((i = 0); (i < 3); (i++)) ;"), body("for (i = 0; i < 3; i++);"))
        assertEquals(listOf("for (; ; ) { break; }"), body("for (;;) { break; }"))
        assertEquals(listOf("for ((i = 0), (j = 1); ; ) ;"), body("for (i = 0, j = 1;;);"))
        assertEquals(listOf("while true if (p >= 50) break;"), body("while (true) if (p >= 50) break;"))
    }

    @Test
    fun labelsBreakAndContinue() {
        assertEquals(
            listOf("outer: for (int i = 1; (i <= 3); (i++)) { for (int j = 1; (j <= 3); (j++)) { if ((i * j) == 4) break outer; if (j > i) continue outer; continue; } }"),
            body("outer:\nfor (int i = 1; i <= 3; i++) {\n for (int j = 1; j <= 3; j++) {\n if (i * j == 4) break outer;\n if (j > i) continue outer;\n continue;\n }\n}"),
        )
    }

    @Test
    fun blocksAndEmptyStatements() {
        assertEquals(listOf("{ int x = 1; { ; } }", ";"), body("{ int x = 1; { ; } } ;"))
    }

    @Test
    fun spansCoverExactlyTheSourceText() {
        val source = wrap("        int total = a + b * 2;\n        total += 1;")
        val statements = parseOk(source).classes.single().methods.single().body.statements
        val decl = statements[0] as Stmt.LocalVar
        assertEquals(Span(3, 9, 3, 31), decl.span)
        val sum = decl.declarators.single().init as Expr.Binary
        assertEquals(Span(3, 21, 3, 30), sum.span)
        assertEquals(Span(3, 23, 3, 24), sum.opSpan)
        assertEquals(Span(3, 25, 3, 30), sum.right.span)
        assertEquals(Span(3, 13, 3, 18), decl.declarators.single().nameSpan)
        val assign = statements[1] as Stmt.ExprStmt
        assertEquals(Span(4, 9, 4, 20), assign.span)
        assertEquals(Span(4, 9, 4, 19), assign.expr.span)
    }

    @Test
    fun arraysParseAsIndexNewArrayAndInitializer() {
        assertEquals(listOf("int[] a = new int[3];"), body("int[] a = new int[3];"))
        assertEquals(listOf("int[] a = {1, (2 + 3)};"), body("int[] a = {1, 2 + 3,};"))
        assertEquals(listOf("int[][] g = new int[2][3];"), body("int[][] g = new int[2][3];"))
        assertEquals(listOf("int[][] g = new int[2][];"), body("int[][] g = new int[2][];"))
        assertEquals(listOf("int[] a = new int[]{1, 2};"), body("int[] a = new int[] {1, 2};"))
        assertEquals(listOf("(g[1][(i + 1)] = 5);"), body("g[1][i + 1] = 5;"))
        assertEquals(listOf("(a[0]++);"), body("a[0]++;"))
        assertEquals(listOf("for (int x : a) { }"), body("for (int x : a) { }"))
        assertEquals(listOf("for (String s : names) { }"), body("for (final String s : names) { }"))
    }

    @Test
    fun aSizeAndAnInitializerTogetherAreASyntaxError() {
        val result = parse(wrap("int[] a = new int[3]{1, 2, 3};"))
        assertTrue(result is ParseResult.Failed)
    }
}
