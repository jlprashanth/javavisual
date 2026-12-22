package com.javavisual.app.ui.viz

import com.javavisual.app.lang.buildRegistry
import com.javavisual.trace.Event
import com.javavisual.trace.FrameState
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.ScopeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The stack view (VISUALIZERS section 8) on TC-D09, `factorial(5)`, read from the catalog: the
 * frames go on to depth 6 and come off with the values 1, 2, 6, 24 and 120.
 */
class StackFramesVizTest {
    private val trace = VizTestPrograms.runCatalog("TC-D09")
    private val index = buildStackFrames(trace)

    private fun callSteps() = trace.steps.filter { it.event is Event.Call }.map { it.index }
    private fun returnSteps() = trace.steps.filter { it.event is Event.Return }.map { it.index }

    @Test
    fun theTraceHasTheStepsTheOtherTestsCountOn() {
        // Start, 5 calls with their checks, 5 returns, the print and the end.
        assertEquals(18, trace.steps.size)
        assertEquals(listOf(1, 3, 5, 7, 9), callSteps())
        assertEquals(listOf(11, 12, 13, 14, 15), returnSteps())
    }

    @Test
    fun framesAreStackedToDepthSixAndTheyAreTakenOffOneByOne() {
        assertEquals(6, index.maxDepth)
        val depths = trace.steps.indices.map { index.at(it).cards.size }
        // Each call puts one frame on. A frame stays on its Return step and is gone on the next, which is
        // why the depth falls at the second Return, not at the first.
        assertEquals(listOf(1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 6, 5, 4, 3, 2, 1, 1), depths)
    }

    @Test
    fun theNewestFrameIsOnTopAndEveryFrameBelowItWaits() {
        val deepest = index.at(9)
        assertEquals(listOf("factorial", "factorial", "factorial", "factorial", "factorial", "main"), deepest.cards.map { it.name })
        // n = 1 on top, then 2, 3, 4, 5 and main at the bottom.
        assertEquals(listOf("1", "2", "3", "4", "5"), deepest.cards.take(5).map { it.scopes.first().first().value })
        assertEquals(listOf("n", "n", "n", "n", "n"), deepest.cards.take(5).map { it.scopes.first().first().name })
        assertEquals(listOf("int", "int", "int", "int", "int"), deepest.cards.take(5).map { it.scopes.first().first().type })
        assertEquals(FrameState.RUNNING, deepest.cards.first().state)
        assertTrue(deepest.cards.drop(1).all { it.waiting })
        // A frame that waits says which line it waits on: the recursive call on line 6, and main's call on line 10.
        assertEquals(listOf(6, 6, 6, 6, 10), deepest.cards.drop(1).map { it.line })
    }

    @Test
    fun aCallBringsANewCardInWithItsParametersFilledAndItsArgumentsNamed() {
        val first = index.at(1)
        assertEquals(listOf("5"), first.arguments)
        val card = first.cards.first()
        assertTrue(card.entering)
        assertEquals(listOf(StackRow("int", "n", "5", changed = true)), card.scopes.first())
        // The caller is not the card that came in.
        assertFalse(first.cards.last().entering)
        // The step after the call is no call: nothing comes in and no argument travels.
        val next = index.at(2)
        assertTrue(next.arguments.isEmpty())
        assertFalse(next.cards.first().entering)
        assertFalse(next.cards.first().scopes.first().first().changed)
    }

    @Test
    fun aReturnPutsTheValueOnTheCardAndTheValuesAre1_2_6_24_120() {
        assertEquals(listOf("1", "2", "6", "24", "120"), index.returns.map { it.value })
        assertEquals(List(5) { "factorial" }, index.returns.map { it.frame })
        assertEquals(listOf(11, 12, 13, 14, 15), index.returns.map { it.step })
        for ((i, step) in returnSteps().withIndex()) {
            val top = index.at(step).cards.first()
            assertTrue(top.returning)
            assertEquals(FrameState.RETURNING, top.state)
            assertEquals(index.returns[i].value, top.returns)
        }
        // Every other step has no card that is returning.
        val others = trace.steps.indices - returnSteps().toSet()
        assertTrue(others.all { step -> index.at(step).cards.none { it.returning || it.returns != null } })
    }

    @Test
    fun theReturnedCardSlidesOutOnTheNextStepAndTheValueLandsInTheFrameThatCalled() {
        for ((i, step) in returnSteps().withIndex()) {
            val next = index.at(step + 1)
            val gone = next.leaving
            assertNotNull("step ${step + 1}", gone)
            assertEquals("factorial", gone!!.name)
            assertEquals(index.returns[i].value, gone.returns)
            // The card that is left on top is the caller, and it has been handed the value.
            assertEquals(index.returns[i].value, next.cards.first().landed)
        }
        // The last value goes to main, which prints it on the step that follows.
        assertEquals("main", index.at(16).cards.first().name)
        assertEquals("120", index.at(16).cards.first().landed)
        // A step that did not follow a return has nothing leaving and nothing landed.
        assertNull(index.at(3).leaving)
        assertNull(index.at(3).cards.first().landed)
        assertNull(index.at(17).leaving)
    }

    @Test
    fun theFrameThatCallsKeepsItsValuesWhileItWaits() {
        // factorial(3) waits with n = 3 for the whole time factorial(2) and factorial(1) run.
        val at = index.at(9)
        val three = at.cards[2]
        assertEquals("3", three.scopes.first().first().value)
        assertEquals(FrameState.WAITING, three.state)
    }

    @Test
    fun mainsOwnVariablesShowAndAnEmptyParameterScopeIsLeftOut() {
        val source = VizTestPrograms.run("int a = 3;\nint b = a + 1;\nSystem.out.println(b);")
        val index = buildStackFrames(source)
        // `String[] args` is never a variable, so the parameter scope has nothing to show.
        assertEquals(listOf(StackRow("int", "a", "3", changed = true)), index.at(1).cards.single().scopes.single())
        assertEquals(
            listOf(StackRow("int", "a", "3", changed = false), StackRow("int", "b", "4", changed = true)),
            index.at(2).cards.single().scopes.single(),
        )
    }

    @Test
    fun theVariableTheStepWroteIsMarkedChanged() {
        val source = VizTestPrograms.run("int a = 3;\na = a + 4;\nSystem.out.println(a);")
        val index = buildStackFrames(source)
        // Declare a, then Assign a.
        assertEquals(listOf(StackRow("int", "a", "3", changed = true)), index.at(1).cards.single().scopes.single())
        assertEquals(listOf(StackRow("int", "a", "7", changed = true)), index.at(2).cards.single().scopes.single())
        assertEquals(listOf(StackRow("int", "a", "7", changed = false)), index.at(3).cards.single().scopes.single())
    }

    @Test
    fun aMethodThatReturnsNothingSaysSo() {
        val source = VizTestPrograms.runFile(
            "public class Main {\n    static void hello() {\n        System.out.println(\"hi\");\n    }\n\n" +
                "    public static void main(String[] args) {\n        hello();\n    }\n}\n",
        )
        val index = buildStackFrames(source)
        val ret = source.steps.first { it.event is Event.Return }.index
        val top = index.at(ret).cards.first()
        assertTrue(top.returning)
        assertNull(top.returns)
        assertTrue(index.returns.single().value == null)
    }

    @Test
    fun aValueReturnedThroughAFinallyLandsOnlyWhenTheFrameHasGone() {
        val trace = VizTestPrograms.runFile(
            "public class Main {\n    static int f() {\n        try {\n            return 7;\n        } finally {\n            System.out.println(\"f\");\n        }\n    }\n" +
                "    public static void main(String[] args) {\n        System.out.println(f());\n    }\n}\n",
        )
        val index = buildStackFrames(trace)
        val returned = trace.steps.indexOfFirst { it.event is Event.Return }
        val inMainAgain = (returned + 1 until trace.steps.size).first { trace.steps[it].frames.size == 1 }
        for (step in returned + 1 until inMainAgain) assertNull("step $step", index.at(step).cards.first().landed)
        assertEquals("7", index.at(inMainAgain).cards.first().landed)
        assertNull(index.at(inMainAgain + 1).cards.first().landed)
    }

    @Test
    fun aValueLandsOnTheCallerEvenWhenTheSameStepCallsAgain() {
        val trace = VizTestPrograms.runFile(
            "public class Main {\n    static int one() {\n        return 1;\n    }\n    static int two() {\n        return 2;\n    }\n" +
                "    public static void main(String[] args) {\n        System.out.println(one() + two());\n    }\n}\n",
        )
        val index = buildStackFrames(trace)
        val second = trace.steps.indexOfLast { it.event is Event.Call }
        val cards = index.at(second).cards
        assertEquals(listOf("two", "main"), cards.map { it.name })
        assertNull(cards[0].landed)
        assertEquals("1", cards[1].landed)
    }

    // ---- Fix-up C: captured variables have a box of their own ----

    @Test
    fun aClosureVariableIsInALabelledBoxOfTheArrowsFrame() {
        val source = "function make(): () => number {\n  let n = 0;\n  return () => {\n    n = n + 1;\n    return n;\n  };\n}\nconst a = make();\na();\n"
        val trace = when (val result = buildRegistry().get(LanguageId.TYPESCRIPT).run(RunRequest(source))) {
            is RunResult.Ran -> result.trace
            is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
        }
        val assign = trace.steps.first { it.line == 4 && it.event is Event.Assign }.index
        val card = buildStackFrames(trace).at(assign).cards.first()
        assertEquals(listOf(ScopeKind.CLOSURE), card.kinds)
        assertEquals("n" to "1", card.scopes.single().single().let { it.name to it.value })
        assertNotNull(scopeLabel(card.kinds.single()))
    }

    @Test
    fun aLambdaCapturedVariableIsLabelledTooAndOtherScopesAreNot() {
        val trace = VizTestPrograms.run("int base = 10;\njava.util.function.Function<Integer, Integer> f = x -> x + base;\nint y = f.apply(1);")
        val call = trace.steps.first { it.event is Event.Call }.index
        val card = buildStackFrames(trace).at(call).cards.first()
        assertEquals(listOf(ScopeKind.PARAMETERS, ScopeKind.LAMBDA), card.kinds)
        assertNull(scopeLabel(ScopeKind.PARAMETERS))
        assertNotNull(scopeLabel(ScopeKind.LAMBDA))
    }
}

