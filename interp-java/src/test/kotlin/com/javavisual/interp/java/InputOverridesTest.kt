package com.javavisual.interp.java

import com.javavisual.trace.Diagnostic
import com.javavisual.trace.DiagnosticKind
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** `RunRequest.inputOverrides`, the inputs of a FILE-mode test (INTERPRETER_SPEC section 10.1). */
class InputOverridesTest {
    private val runtime = JavaRuntime()

    private fun file(vararg body: String): String =
        "public class Main {\n    public static void main(String[] args) {\n" + body.joinToString("") { "        $it\n" } + "    }\n}\n"

    private fun run(source: String, inputs: Map<String, String>): RunResult = runtime.run(RunRequest(source, inputOverrides = inputs))

    private fun trace(source: String, inputs: Map<String, String>): Trace = when (val result = run(source, inputs)) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
    }

    private fun rejected(source: String, inputs: Map<String, String>): List<Diagnostic> = when (val result = run(source, inputs)) {
        is RunResult.Rejected -> result.diagnostics
        is RunResult.Ran -> throw AssertionError("it ran and printed ${result.trace.stdout}")
    }

    @Test
    fun theValueOfTheTestReplacesTheLearnersOwn() {
        val source = file("int n = 3;", "System.out.println(n * 2);")
        assertEquals("6\n", trace(source, emptyMap()).stdout)
        assertEquals("10\n", trace(source, mapOf("n" to "5")).stdout)
    }

    @Test
    fun theTraceShowsTheProgramThatRan() {
        val ran = trace(file("int n = 3;", "System.out.println(n);"), mapOf("n" to "12"))
        assertTrue(ran.source, "int n = 12;" in ran.source)
        // The step that declares n is told with the new value.
        assertTrue(ran.steps.any { "12" in it.narration && it.line == 3 })
    }

    @Test
    fun severalInputsAreReplacedWhereverTheyStand() {
        val source = file("int rows = 1, cols = 1;", "String word = \"a\";", "System.out.println(rows + \" \" + cols + \" \" + word);")
        val inputs = mapOf("word" to "\"long text\"", "rows" to "20", "cols" to "300")
        assertEquals("20 300 long text\n", trace(source, inputs).stdout)
    }

    @Test
    fun aWholeExpressionIsReplaced() {
        val source = file("int n = (1 + 2) * 3;", "System.out.println(n);")
        assertEquals("-4\n", trace(source, mapOf("n" to "-4")).stdout)
    }

    @Test
    fun onlyTheFirstDeclarationDirectlyInMainCounts() {
        val source = file("{", "    int n = 1;", "    System.out.println(n);", "}", "int n = 2;", "System.out.println(n);")
        assertEquals("1\n7\n", trace(source, mapOf("n" to "7")).stdout)
    }

    @Test
    fun aMissingVariableGivesH001() {
        val diagnostic = rejected(file("int count = 3;", "System.out.println(count);"), mapOf("n" to "5")).single()
        assertEquals("H001", diagnostic.code)
        assertEquals(DiagnosticKind.HARNESS, diagnostic.kind)
        assertEquals("The tests need a variable named n declared in main.", diagnostic.message)
    }

    @Test
    fun aVariableWithoutAValueGivesH001() {
        val diagnostics = rejected(file("int n;", "n = 3;", "System.out.println(n);"), mapOf("n" to "5"))
        assertEquals(listOf("H001"), diagnostics.map { it.code })
    }

    @Test
    fun aVariableDeclaredOnlyInsideABlockGivesH001() {
        val source = file("for (int n = 0; n < 2; n++) {", "    System.out.println(n);", "}")
        assertEquals(listOf("H001"), rejected(source, mapOf("n" to "5")).map { it.code })
    }

    @Test
    fun whatTheLearnerWroteWrongIsReportedBeforeTheMissingInput() {
        val syntax = rejected(file("int count = 3", "System.out.println(count);"), mapOf("n" to "5"))
        assertEquals(listOf("S001"), syntax.map { it.code })
        val unsupported = rejected(file("Scanner in = new Scanner(System.in);"), mapOf("n" to "5"))
        assertTrue(unsupported.isNotEmpty() && unsupported.all { it.kind == DiagnosticKind.UNSUPPORTED })
    }

    @Test
    fun aProgramWithoutMainIsToldSoAndNotAboutInputs() {
        val diagnostics = rejected("public class Main {\n}\n", mapOf("n" to "5"))
        assertEquals(listOf("E010"), diagnostics.map { it.code })
    }

    @Test
    fun checkDoesNotKnowInputs() {
        // `check` is for the editor: it sees the learner's text as it is.
        assertTrue(runtime.check(file("int count = 3;", "System.out.println(count);")).isEmpty())
    }
}
