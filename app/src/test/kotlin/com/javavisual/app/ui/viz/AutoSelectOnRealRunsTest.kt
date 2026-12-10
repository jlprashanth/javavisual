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
    fun onlyTheFourVisualizersBuiltSoFarHaveAView() {
        assertTrue(hasView(VizSpec.IterationTable(1, emptyList())))
        assertTrue(hasView(VizSpec.CounterGrid(1, 2)))
        assertTrue(hasView(VizSpec.CharGrid))
        assertTrue(hasView(VizSpec.DigitPeel("n")))
        assertFalse(hasView(VizSpec.ExceptionUnwind))
        assertFalse(hasView(VizSpec.EventLoop))
    }
}
