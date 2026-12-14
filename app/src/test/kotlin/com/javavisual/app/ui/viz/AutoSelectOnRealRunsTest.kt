package com.javavisual.app.ui.viz

import com.javavisual.trace.viz.VizAutoSelect
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the Lab offers for programs the interpreter really ran. `VizAutoSelectTest` in `:trace`
 * checks each rule on hand-made traces; this checks the rules against real ones.
 */
class AutoSelectOnRealRunsTest {
    private fun select(body: String): List<VizSpec> = VizAutoSelect.select(VizTestPrograms.run(body))

    private fun heap(body: String): List<VizSpec> = select(body).filterIsInstance<VizSpec.HeapGraph>()

    @Test
    fun nestedLoopsThatPrintLinesGetTheGridAndTheCharacterGrid() {
        assertEquals(listOf(VizSpec.CounterGrid(4, 5), VizSpec.CharGrid), select(VizTestPrograms.TRIANGLE))
    }

    @Test
    fun aSingleLoopGetsTheTableWithTheVariablesItAssigns() {
        // One line of output is not a pattern: the plain console shows it.
        assertEquals(listOf(VizSpec.IterationTable(5, listOf("sum", "i"))), select(VizTestPrograms.WHILE_SUM))
        // The counter of a `for` is assigned first, in the init part.
        assertEquals(listOf(VizSpec.IterationTable(4, listOf("i", "sum"))), select(VizTestPrograms.FOR_SUM))
    }

    @Test
    fun twoInnerLoopsInOneOuterLoopGiveTheGridOfThePairThatRunsMore() {
        // Spaces on line 5 (3 body steps in all), stars on line 8 (6).
        val pyramid = "int n = 3;\nfor (int i = 1; i <= n; i++) {\n    for (int s = 1; s <= n - i; s++) {\n        System.out.print(\" \");\n    }\n" +
            "    for (int j = 1; j <= i; j++) {\n        System.out.print(\"*\");\n    }\n    System.out.println();\n}"
        assertEquals(listOf(VizSpec.CounterGrid(4, 8), VizSpec.CharGrid), select(pyramid))
    }

    @Test
    fun peelingDigitsIsRecognisedFromTheSourceOfTheSteps() {
        val reverse = "int n = 1234;\nint rev = 0;\nwhile (n > 0) {\n    int d = n % 10;\n    rev = rev * 10 + d;\n    n = n / 10;\n}"
        assertEquals(listOf(VizSpec.DigitPeel("n", "d", "rev"), VizSpec.IterationTable(5, listOf("d", "rev", "n"))), select(reverse))
        val shortForm = "int n = 907;\nint sum = 0;\nwhile (n > 0) {\n    sum += n % 10;\n    n /= 10;\n}"
        assertEquals(listOf(VizSpec.DigitPeel("n"), VizSpec.IterationTable(5, listOf("sum", "n"))), select(shortForm))
    }

    @Test
    fun aCrashGetsTheUnwindViewAndAPlainProgramGetsNothing() {
        assertEquals(listOf(VizSpec.ExceptionUnwind), select("int a = 1;\nint b = 0;\nSystem.out.println(a / b);"))
        assertEquals(emptyList<VizSpec>(), select("int a = 7;\nSystem.out.println(a);"))
    }

    @Test
    fun recursionGetsTheCallTreeAndTheStack() {
        // TC-D09 and TC-D11 from the catalog: a method that calls itself.
        val expected = mapOf(
            "TC-D09" to listOf(VizSpec.CallTree(), VizSpec.StackFrames),
            // It prints two lines, so rule 12 adds the character grid after the two views of the calls.
            "TC-D11" to listOf(VizSpec.CallTree(), VizSpec.StackFrames, VizSpec.CharGrid),
        )
        for ((id, views) in expected) {
            val chosen = VizAutoSelect.select(VizTestPrograms.runCatalog(id))
            assertEquals(id, views, chosen)
            assertTrue(id, chosen.all { hasView(it) })
        }
        // A method that does not call itself gets the stack only.
        val twice = VizTestPrograms.runFile(
            "public class Main {\n    static int twice(int x) {\n        return x + x;\n    }\n\n" +
                "    public static void main(String[] args) {\n        System.out.println(twice(4));\n    }\n}\n",
        )
        assertEquals(listOf(VizSpec.StackFrames), VizAutoSelect.select(twice))
    }

    @Test
    fun onlyTheVisualizersBuiltSoFarHaveAView() {
        assertTrue(hasView(VizSpec.IterationTable(1, emptyList())))
        assertTrue(hasView(VizSpec.CounterGrid(1, 2)))
        assertTrue(hasView(VizSpec.CharGrid))
        assertTrue(hasView(VizSpec.DigitPeel("n")))
        assertTrue(hasView(VizSpec.StackFrames))
        assertTrue(hasView(VizSpec.CallTree()))
        assertTrue(hasView(VizSpec.IndexedBoxes(listOf("a"))))
        assertTrue(hasView(VizSpec.HeapGraph(showStrings = true)))
        assertTrue(hasView(VizSpec.HashBuckets("m")))
        assertTrue(hasView(VizSpec.ExceptionUnwind))
        assertFalse(hasView(VizSpec.StreamPipeline))
        assertTrue(hasView(VizSpec.EventLoop))
    }

    // ---- Text (J7, M34): rule 8 also fires for a StringBuilder, and for text that the program indexes ----

    @Test
    fun aWordWalkedWithCharAtGetsTheBoxesWithTheIndexAsPointer() {
        // TC-H06: `word.charAt(i)` in a loop. `vowels` is an int too, but it is not used as an index.
        val specs = VizAutoSelect.select(VizTestPrograms.runCatalog("TC-H06"))
        val boxes = specs.filterIsInstance<VizSpec.IndexedBoxes>().single()
        assertEquals(listOf("word"), boxes.vars)
        assertEquals(listOf("i"), boxes.pointers)
    }

    @Test
    fun aBuilderGetsTheBoxesAndAStringThatIsOnlyPrintedDoesNot() {
        assertEquals(listOf(VizSpec.IndexedBoxes(listOf("sb"), emptyList())), select("StringBuilder sb = new StringBuilder(\"ab\");\nsb.append(\"c\");\nSystem.out.println(sb);"))
        assertEquals(emptyList<VizSpec>(), select("String s = \"hey\";\nString t = s.toUpperCase();\nSystem.out.println(s + t);"))
    }

    @Test
    fun theIndexesOfSubstringAndSetCharAtArePointersToo() {
        val specs = select("String s = \"hello\";\nint a = 1;\nint b = 3;\nString t = s.substring(a, b);\nStringBuilder sb = new StringBuilder(t);\nint k = 0;\nsb.setCharAt(k, 'X');")
        val boxes = specs.filterIsInstance<VizSpec.IndexedBoxes>().single()
        assertEquals(listOf("sb", "s"), boxes.vars.sorted().reversed())
        assertEquals(setOf("a", "b", "k"), boxes.pointers.toSet())
    }

    // ---- Identity (M34b): rule 7 also fires for == between two Strings or wrapper objects ----

    @Test
    fun comparingTwoStringsWithEqualsEqualsGetsTheHeapGraphWithStrings() {
        // TC-H01: `a == b`, `a == c`, ... on Strings. It has no class of its own, so only this rule can offer the Heap tab.
        val specs = VizAutoSelect.select(VizTestPrograms.runCatalog("TC-H01"))
        assertEquals(listOf(VizSpec.HeapGraph(showStrings = true)), specs.filterIsInstance<VizSpec.HeapGraph>())
        assertTrue(specs.all { hasView(it) })
    }

    @Test
    fun comparingTwoWrapperObjectsGetsItToo() {
        val specs = select("Integer p = 128;\nInteger q = 128;\nSystem.out.println(p == q);")
        assertEquals(listOf(VizSpec.HeapGraph(showStrings = true)), specs)
        assertEquals(listOf(VizSpec.HeapGraph(showStrings = true)), heap("Integer p = 128;\nInteger q = 128;\nboolean b = p != q;"))
    }

    @Test
    fun numbersEqualsAndMethodResultsDoNotGetIt() {
        // int == int compares values; equals asks about the values inside; `a == b.intern()` is not a comparison of a and b.
        assertEquals(emptyList<VizSpec>(), heap("int a = 5;\nint b = 5;\nSystem.out.println(a == b);"))
        assertEquals(emptyList<VizSpec>(), heap("String a = \"hi\";\nString b = \"hi\";\nSystem.out.println(a.equals(b));"))
        assertEquals(emptyList<VizSpec>(), heap("Integer p = 128;\nint q = 128;\nSystem.out.println(p == q);"))
        assertEquals(emptyList<VizSpec>(), heap("String a = \"hi\";\nString s = null;\nSystem.out.println(s == null);\nSystem.out.println(a.length() == 2);"))
        assertEquals(emptyList<VizSpec>(), heap("String a = \"hi\";\nString e = \"h\" + a.substring(1);\nSystem.out.println(a != e.intern());"))
    }
}
