package com.javavisual.interp.java

import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.WriteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** `assemble` in `FUNCTIONS` mode (INTERPRETER_SPEC section 10.1): the learner's methods, and a generated `main` that is the test's driver. */
class FunctionsModeTest {
    private val runtime = JavaRuntime()

    private fun run(source: String): RunResult = runtime.run(RunRequest(source))

    private fun trace(source: String): Trace = when (val result = run(source)) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
    }

    @Test
    fun theMethodsSitInTheClassAndTheDriverIsTheBodyOfMain() {
        val assembled = runtime.assemble(
            WriteMode.FUNCTIONS,
            code = listOf("static int triple(int x) {", "    return x * 3;", "}"),
            driver = listOf("int a = triple(4);", "System.out.println(a);"),
        )
        assertEquals(
            "public class Main {\n" +
                "    static int triple(int x) {\n" +
                "        return x * 3;\n" +
                "    }\n" +
                "\n" +
                "    public static void main(String[] args) {\n" +
                "        int a = triple(4);\n" +
                "        System.out.println(a);\n" +
                "    }\n" +
                "}\n",
            assembled.source,
        )
        assertEquals(2, assembled.editableFromLine)
        assertEquals(3, assembled.editableLineCount)
        assertEquals(4, assembled.indent)
        assertEquals("12\n", trace(assembled.source).stdout)
    }

    @Test
    fun staticFieldsMayComeBeforeTheMethodsAndAfterThem() {
        val before = runtime.assemble(
            WriteMode.FUNCTIONS,
            code = listOf("static int total = 0;", "static int calls = 0;", "", "static int add(int n) {", "    calls++;", "    total += n;", "    return total;", "}"),
            driver = listOf("add(5);", "System.out.println(add(3) + \" \" + calls);"),
        )
        assertEquals("8 2\n", trace(before.source).stdout)
        assertEquals(2, before.editableFromLine)
        assertEquals(8, before.editableLineCount)
        // The field is the first line of the learner's code, so it is line 2 of the program.
        assertEquals("    static int total = 0;", before.source.split('\n')[1])

        val after = runtime.assemble(
            WriteMode.FUNCTIONS,
            code = listOf("static int add(int n) {", "    total += n;", "    return total;", "}", "", "static int total = 10;"),
            driver = listOf("System.out.println(add(5));"),
        )
        assertEquals("15\n", trace(after.source).stdout)
    }

    @Test
    fun blankLinesStayEmptyAndEveryLineOfCodeMovesFourToTheRight() {
        val assembled = runtime.assemble(
            WriteMode.FUNCTIONS,
            code = listOf("static int a() {", "", "    return 1;", "}"),
            driver = listOf("System.out.println(a());", "", "System.out.println(a());"),
        )
        val lines = assembled.source.removeSuffix("\n").split('\n')
        assertEquals(listOf("public class Main {", "    static int a() {", "", "        return 1;", "    }", ""), lines.take(6))
        // No line ends in blanks.
        assertTrue(lines.none { it.endsWith(" ") })
        assertEquals("1\n1\n", trace(assembled.source).stdout)
    }

    @Test
    fun theLearnersFirstLineIsWhereAssembleSaysItIs() {
        val assembled = runtime.assemble(WriteMode.FUNCTIONS, code = listOf("static int one() {", "    return 1;", "}"), driver = listOf("System.out.println(one());"))
        val ran = trace(assembled.source)
        // The Call step is on the declaration line, which is the first line of the learner's code.
        assertEquals(assembled.editableFromLine, ran.steps.first { it.event is com.javavisual.trace.Event.Call }.line)
    }

    @Test
    fun givenLinesAreNotPartOfThisMode() {
        assertThrows(IllegalArgumentException::class.java) {
            runtime.assemble(WriteMode.FUNCTIONS, code = listOf("static void f() {", "}"), given = listOf("int x = 1;"))
        }
    }

    @Test
    fun typesModeIsStillNotBuilt() {
        assertThrows(UnsupportedOperationException::class.java) { runtime.assemble(WriteMode.TYPES, code = listOf("class A {", "}")) }
    }

    // ---- What the runtime says about a driver line (the five rules of LESSON_FORMAT section 10 read these codes) ----

    private fun diagnosticsOf(code: List<String>, driver: List<String>): List<Pair<String, Int>> {
        val assembled = runtime.assemble(WriteMode.FUNCTIONS, code, driver = driver)
        val result = run(assembled.source) as? RunResult.Rejected ?: throw AssertionError("it ran")
        return result.diagnostics.map { it.code to it.span.startLine }
    }

    @Test
    fun aVoidMethodUsedAsAValueIsE008OnTheDriverLine() {
        val found = diagnosticsOf(listOf("static void f(int n) {", "    System.out.println(n);", "}"), listOf("System.out.println(f(1));"))
        assertEquals(listOf("E008" to 7), found.take(1))
    }

    @Test
    fun aMethodThatIsNotStaticIsE011OnTheDriverLine() {
        assertEquals(listOf("E011" to 7), diagnosticsOf(listOf("int f(int n) {", "    return n;", "}"), listOf("System.out.println(f(1));")).take(1))
    }

    @Test
    fun theWrongNumberOfArgumentsIsE009AndAnUnknownNameIsE010() {
        assertEquals(listOf("E009" to 7), diagnosticsOf(listOf("static int f(int a, int b) {", "    return a;", "}"), listOf("System.out.println(f(1));")).take(1))
        assertEquals(listOf("E010" to 7), diagnosticsOf(listOf("static int g(int n) {", "    return n;", "}"), listOf("System.out.println(f(1));")).take(1))
    }

    @Test
    fun aValueOfAnotherTypeIsE002OrE003OnTheDriverLine() {
        val found = diagnosticsOf(listOf("static String f(int n) {", "    return \"\" + n;", "}"), listOf("int r = f(1);", "System.out.println(r);"))
        assertTrue(found.toString(), found.first().first in listOf("E002", "E003"))
        assertEquals(7, found.first().second)
    }
}
