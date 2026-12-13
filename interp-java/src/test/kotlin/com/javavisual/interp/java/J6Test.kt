package com.javavisual.interp.java

import com.javavisual.trace.Event
import com.javavisual.trace.Limits
import com.javavisual.trace.LimitKind
import com.javavisual.trace.Loc
import com.javavisual.trace.Outcome
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Trace
import com.javavisual.trace.WriteMode
import com.javavisual.trace.brief
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Level J6: arrays, for-each, `Arrays`. The catalog's J6 cases are `CatalogTest`; this holds what they do not pin down. */
class J6Test {
    private val runtime = JavaRuntime()

    private fun wrap(body: String, imports: Boolean = true): String =
        (if (imports) "import java.util.Arrays;\n" else "") +
            "public class Main {\n    public static void main(String[] args) {\n$body\n    }\n}\n"

    private fun ran(source: String, limits: Limits = Limits()): Trace = when (val result = runtime.run(RunRequest(source, limits))) {
        is RunResult.Ran -> result.trace
        is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}\n$source")
    }

    private fun body(body: String, limits: Limits = Limits()): Trace = ran(wrap(body), limits)

    private fun codes(source: String): List<String> = runtime.check(source).map { "${it.code}@${it.span.startLine}:${it.message}" }

    private fun sameAsJava(source: String) {
        val real = DifferentialRunner.run(source)
        val ours = ran(source)
        assertEquals(source, real.stdout, ours.stdout)
        assertEquals(source, real.exceptionType, (ours.outcome as? Outcome.Uncaught)?.typeName)
        if (real.exceptionType != "NullPointerException") {
            assertEquals(source, real.exceptionMessage, (ours.outcome as? Outcome.Uncaught)?.message)
        }
    }

    // ---- Same as the JDK ----

    @Test
    fun agreesWithTheJdk() {
        sameAsJava(wrap("int[] a = new int[3];\nSystem.out.println(a[3]);"))
        sameAsJava(wrap("int[] a = new int[3];\nSystem.out.println(a[-1]);"))
        sameAsJava(wrap("int[] a = new int[0];\na[0] = 1;"))
        sameAsJava(wrap("int[] a = new int[-4];"))
        sameAsJava(wrap("int[] a = {5, 3, 9, 1};\nArrays.sort(a);\nSystem.out.println(Arrays.toString(a));"))
        sameAsJava(wrap("String[] s = {\"pear\", \"apple\", \"fig\"};\nArrays.sort(s);\nSystem.out.println(Arrays.toString(s));"))
        sameAsJava(wrap("double[] d = new double[2];\nboolean[] b = new boolean[2];\nString[] t = new String[2];\nchar[] c = new char[2];\n" +
            "System.out.println(Arrays.toString(d) + Arrays.toString(b) + Arrays.toString(t));\nSystem.out.println((int) c[0]);"))
        sameAsJava(wrap("int[] a = {1, 2, 3};\nint[] b = Arrays.copyOf(a, 5);\nSystem.out.println(Arrays.toString(b));\nSystem.out.println(Arrays.toString(Arrays.copyOf(a, 2)));"))
        sameAsJava(wrap("int[] a = new int[4];\nArrays.fill(a, 7);\nSystem.out.println(Arrays.toString(a) + Arrays.equals(a, new int[]{7, 7, 7, 7}));"))
        sameAsJava(wrap("int[][] g = {{1, 2}, {3}, {}};\nSystem.out.println(Arrays.deepToString(g) + g[1].length);"))
        sameAsJava(wrap("int[][] g = new int[2][];\nSystem.out.println(g[0]);\ng[0][0] = 1;"))
        sameAsJava(wrap("char[] c = {'h', 'i'};\nSystem.out.println(c);\nSystem.out.print(c);\nSystem.out.println();"))
        sameAsJava(wrap("long[] l = {1, 2};\nl[0] += 5;\nl[1]++;\nSystem.out.println(l[0] + l[1]);\nbyte[] b = {1};\nb[0] += 200;\nSystem.out.println(b[0]);"))
        sameAsJava(wrap("int i = 0;\nint[] a = new int[3];\na[i++] = i;\na[i] = i++ + 10;\nSystem.out.println(Arrays.toString(a) + i);"))
        sameAsJava(wrap("int[] a = {1, 2, 3};\nint sum = 0;\nfor (int x : a) {\n    sum += x;\n    a[2] = 10;\n}\nSystem.out.println(sum);"))
        sameAsJava(wrap("Integer[] a = {3, 1, 2};\nArrays.sort(a);\nint t = 0;\nfor (int x : a) t += x;\nSystem.out.println(t + Arrays.toString(a));"))
        sameAsJava(wrap("int[] a = null;\nfor (int x : a) { }"))
        sameAsJava(wrap("int[] a = null;\na[0] = 1;"))
    }

    // ---- Messages ----

    @Test
    fun outOfBoundsMessageIsTheJdksAndNamesTheLength() {
        val trace = body("int[] a = new int[3];\nint i = 3;\na[i] = 1;")
        val outcome = trace.outcome as Outcome.Uncaught
        assertEquals("ArrayIndexOutOfBoundsException", outcome.typeName)
        assertEquals("Index 3 out of bounds for length 3", outcome.message)
        val throwStep = trace.steps.first { it.event is Event.Throw }
        assertEquals("a[3] is not allowed: a has 3 elements, numbered 0 to 2. Java throws ArrayIndexOutOfBoundsException.", throwStep.narration)
    }

    @Test
    fun negativeSizeMessageIsJustTheSize() {
        val outcome = body("int n = -1;\nint[] a = new int[n];").outcome as Outcome.Uncaught
        assertEquals("NegativeArraySizeException", outcome.typeName)
        assertEquals("-1", outcome.message)
    }

    @Test
    fun arraysNeedsAnImportAsWithJavac() {
        val source = wrap("int[] a = new int[3];\nSystem.out.println(Arrays.toString(a));", imports = false)
        val diagnostics = runtime.check(source)
        assertEquals(listOf("E029"), diagnostics.map { it.code })
        assertEquals(4, diagnostics[0].span.startLine)
        assertEquals("Arrays needs an import.", diagnostics[0].message)
        assertEquals("Add import java.util.Arrays; above the class.", diagnostics[0].hint)
        assertEquals(emptyList<String>(), codes(wrap("System.out.println(Arrays.toString(new int[1]));", imports = true)))
        assertEquals(emptyList<String>(), codes("import java.util.*;\n" + wrap("System.out.println(Arrays.toString(new int[1]));", imports = false)))
        assertEquals(emptyList<String>(), codes(wrap("System.out.println(java.util.Arrays.toString(new int[1]));", imports = false)))
    }

    @Test
    fun inFunctionsModeTheImportMessageSaysThereIsNoPlaceForOne() {
        val assembled = runtime.assemble(
            WriteMode.FUNCTIONS,
            code = listOf("static String show(int[] a) {", "    return Arrays.toString(a);", "}"),
            driver = listOf("System.out.println(show(new int[2]));"),
        )
        val diagnostics = runtime.check(assembled.source)
        assertEquals(1, diagnostics.size)
        assertEquals("E029", diagnostics[0].code)
        assertEquals("Arrays needs an import, and this exercise has no place for one.", diagnostics[0].message)
        assertEquals("Write java.util.Arrays in full where you use it, or use a loop instead.", diagnostics[0].hint)
        // The same program with the name written in full runs.
        val full = runtime.assemble(
            WriteMode.FUNCTIONS,
            code = listOf("static String show(int[] a) {", "    return java.util.Arrays.toString(a);", "}"),
            driver = listOf("System.out.println(show(new int[2]));"),
        )
        assertEquals(emptyList<String>(), runtime.check(full.source).map { it.code })
    }

    @Test
    fun compileErrorsOfArrays() {
        assertEquals(listOf("E013"), codes(wrap("int[] a = new int[3];\na.length++;")).map { it.substringBefore("@") })
        assertEquals(listOf("E013"), codes(wrap("int[] a = new int[3];\na.length = 4;")).map { it.substringBefore("@") })
        assertEquals(listOf("E018"), codes(wrap("int[] a = new int[3];\nSystem.out.println(a.length());")).map { it.substringBefore("@") })
        assertEquals(listOf("E032"), codes(wrap("int n = 3;\nfor (int x : n) { }")).map { it.substringBefore("@") })
        assertEquals(listOf("E002"), codes(wrap("int[] a = new int[2.5];")).map { it.substringBefore("@") })
        assertEquals(listOf("E003"), codes(wrap("int[] a = {1, \"x\"};")).map { it.substringBefore("@") })
        assertEquals(listOf("E003"), codes(wrap("int[] a = new int[3];\nint b = a;")).map { it.substringBefore("@") })
        assertEquals(listOf("E003"), codes(wrap("int[] a = new int[3];\nString s = a[0];")).map { it.substringBefore("@") })
        assertEquals(listOf("E003"), codes(wrap("int[] a = {1, 2};\nfor (String s : a) { }")).map { it.substringBefore("@") })
    }

    @Test
    fun theArgsParameterIsNamedNotBlamed() {
        val d = runtime.check(wrap("System.out.println(args.length);"))
        assertEquals(1, d.size)
        assertEquals("Not supported yet: the args parameter of main.", d[0].message)
    }

    // ---- Steps ----

    @Test
    fun forEachMakesACheckAndANewVariablePerRound() {
        val trace = body("int[] nums = {4, 7};\nint sum = 0;\nfor (int x : nums) {\n    sum += x;\n}")
        assertEquals(
            listOf(
                "Declare(nums=[4, 7])", "Declare(sum=0)",
                "Condition(true)", "Declare(x=4)", "Assign(sum 0->4 +=)",
                "Condition(true)", "Declare(x=7)", "Assign(sum 4->11 +=)",
                "Condition(false)",
            ),
            trace.steps.map { it.event.brief(it.heap) }.filter { it != "Start" && it != "End" },
        )
        val conditions = trace.steps.filter { it.event is Event.Condition }.map { it.event as Event.Condition }
        assertEquals(listOf(true, true, false), conditions.map { it.result })
        assertEquals(listOf("0 < 2", "1 < 2", "2 < 2"), conditions.map { it.evaluated })
        assertEquals("int x : nums", conditions[0].text)
        // The loop variable is gone after the last check, and a round's variable is its own.
        val last = trace.steps[trace.steps.size - 2]
        assertTrue(last.frames.last().scopes.flatMap { it.variables }.none { it.name == "x" })
    }

    @Test
    fun theLoopVariableIsACopyOfTheElement() {
        val trace = body("int[] a = {1, 2};\nfor (int x : a) {\n    x = x * 10;\n}\nSystem.out.println(a[0] + \" \" + a[1]);")
        assertEquals("1 2\n", trace.stdout)
    }

    @Test
    fun readingAnElementIsRecordedInStepReads() {
        val trace = body("int[] a = {10, 20, 30};\nint i = 1;\nint v = a[i];\nint w = a[0] + a[2];")
        val declares = trace.steps.filter { it.event is Event.Declare }
        val reads = declares.map { s -> s.reads.filterIsInstance<Loc.Element>().map { it.index } }
        assertEquals(listOf(emptyList<Int>(), emptyList(), listOf(1), listOf(0, 2)), reads)
    }

    @Test
    fun forEachDeclareReadsTheElementItCopies() {
        val trace = body("int[] a = {10, 20};\nfor (int x : a) { }")
        val declares = trace.steps.filter { it.event is Event.Declare }.drop(1)
        assertEquals(listOf(listOf(0), listOf(1)), declares.map { s -> s.reads.filterIsInstance<Loc.Element>().map { it.index } })
    }

    @Test
    fun elementWriteIsOneAssignStepAtAnElement() {
        val trace = body("int[] a = new int[3];\na[1] = 5;")
        val step = trace.steps.first { it.event is Event.Assign }
        assertEquals("Assign([1] 0->5 =)", step.event.brief(step.heap))
    }

    @Test
    fun sortAndFillAreOneOpStepEach() {
        val trace = body("int[] a = {3, 1, 2};\nArrays.sort(a);\nArrays.fill(a, 9);")
        val ops = trace.steps.filter { it.event is Event.Op }
        assertEquals(2, ops.size)
        assertEquals("Arrays.sort(a) puts the elements in order: [1, 2, 3].", ops[0].narration)
        assertEquals("Arrays.fill(a, 9) gives every element the value 9: [9, 9, 9].", ops[1].narration)
    }

    @Test
    fun twoVariablesCanHoldTheSameArray() {
        val trace = body("int[] a = {1, 2, 3};\nint[] b = a;\nb[0] = 99;\nSystem.out.println(a[0]);")
        assertEquals("99\n", trace.stdout)
        val step = trace.steps.last { it.event is Event.Declare }
        val vars = step.frames.last().scopes.flatMap { it.variables }
        assertEquals(vars.first { it.name == "a" }.value, vars.first { it.name == "b" }.value)
    }

    // ---- Limits ----

    @Test
    fun aHugeArrayEndsTheRunWithTheHeapLimitNotACrash() {
        val trace = body("int[] a = new int[2000000000];\nSystem.out.println(a.length);")
        assertEquals(Outcome.LimitHit(LimitKind.HEAP), trace.outcome)
        val total = body("int[][] g = new int[1000][1000];\nSystem.out.println(g.length);", Limits(maxArrayElements = 500_000))
        assertEquals(Outcome.LimitHit(LimitKind.HEAP), total.outcome)
    }

    @Test
    fun elementWritesInALongLoopStayWithinTheStepLimit() {
        val trace = body("int[] a = new int[100];\nfor (int i = 0; i < 100000; i++) {\n    a[i % 100] = i;\n}", Limits(maxSteps = 500))
        assertEquals(Outcome.LimitHit(LimitKind.STEPS), trace.outcome)
    }
}
