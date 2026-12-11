package com.javavisual.app.ui.viz

import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The call tree (VISUALIZERS section 9) on TC-D11, `fib(5)`, and TC-D09, read from the catalog:
 * 15 calls, the repeated `fib(2)` sharing a tint, and finished subtrees folding away.
 */
class CallTreeVizTest {
    private val fib = VizTestPrograms.runCatalog("TC-D11")
    private val tree = buildCallTree(fib, VizSpec.CallTree())

    /** The fifteen calls in the order they are made: a walk down the tree, the call that is made first on the left. */
    private val labels = listOf(
        "fib(5)", "fib(4)", "fib(3)", "fib(2)", "fib(1)", "fib(0)", "fib(1)", "fib(2)", "fib(1)", "fib(0)", "fib(3)", "fib(2)", "fib(1)", "fib(0)", "fib(1)",
    )

    @Test
    fun fib5Makes15CallsInTheOrderOfAWalkDownTheTree() {
        assertEquals(15, tree.nodes.size)
        assertEquals(labels, tree.nodes.map { it.label })
        assertEquals(listOf(0, 1, 2, 3, 4, 4, 3, 2, 3, 3, 1, 2, 3, 3, 2), tree.nodes.map { it.depth })
        // Every call hangs from the one that made it.
        assertEquals(listOf(-1, 0, 1, 2, 3, 3, 2, 1, 7, 7, 0, 10, 11, 11, 10), tree.nodes.map { it.parent })
    }

    @Test
    fun everyCallKnowsTheStepItWasMadeAndTheStepItReturnedAndWhatItGave() {
        assertTrue(tree.nodes.all { it.returnedAt != null && it.endedAt == it.returnedAt })
        assertTrue(tree.nodes.all { it.calledAt < it.returnedAt!! })
        // A call returns after the calls it made.
        assertTrue(tree.nodes[0].returnedAt!! > tree.nodes[14].returnedAt!!)
        assertEquals(
            listOf("5", "3", "2", "1", "1", "0", "1", "1", "1", "0", "2", "1", "1", "0", "1"),
            tree.nodes.map { it.result },
        )
        // The root's subtree is all 15 calls; a call that calls nothing is its own subtree.
        assertEquals(14, tree.nodes[0].lastInSubtree)
        assertEquals(5, tree.nodes[5].lastInSubtree)
        assertEquals(9, tree.nodes[7].lastInSubtree)
    }

    @Test
    fun theRepeatedFib2NodesShareATint() {
        val tints = tree.nodes.groupBy({ it.label }, { it.tint })
        // fib(2) is made three times, and all three have the same tint.
        assertEquals(3, tints.getValue("fib(2)").size)
        assertEquals(1, tints.getValue("fib(2)").toSet().size)
        assertTrue(tints.getValue("fib(2)").first() >= 0)
        // So are the others that repeat: fib(1) five times, fib(0) three times, fib(3) twice.
        assertEquals(5, tints.getValue("fib(1)").size)
        for (label in listOf("fib(1)", "fib(0)", "fib(3)")) {
            assertEquals(label, 1, tints.getValue(label).toSet().size)
            assertTrue(label, tints.getValue(label).first() >= 0)
        }
        // They are told apart from each other, and a call made once has no tint.
        val repeated = listOf("fib(3)", "fib(2)", "fib(1)", "fib(0)").map { tints.getValue(it).first() }
        assertEquals(repeated.size, repeated.toSet().size)
        assertEquals(-1, tints.getValue("fib(5)").single())
        assertEquals(-1, tints.getValue("fib(4)").single())
    }

    @Test
    fun theTreeGrowsAsTheCallsAreMade() {
        val counts = fib.steps.indices.map { tree.at(it).callsSoFar }
        assertEquals(0, counts.first())
        assertEquals(15, counts.last())
        // It never shrinks as the run goes on, and each call adds one.
        assertTrue(counts.zipWithNext().all { (a, b) -> b == a || b == a + 1 })
        assertEquals((0..15).toList(), counts.distinct())
        // On the step a call is made, its line is the last one and it is the executing one.
        val at = tree.nodes[3].calledAt
        val state = tree.at(at)
        assertEquals(4, state.callsSoFar)
        assertEquals(listOf("fib(5)", "fib(4)", "fib(3)", "fib(2)"), state.rows.map { it.label })
        assertEquals(3, state.activeRow)
        assertTrue(state.rows.all { it.onPath })
        assertTrue(state.rows.none { it.finished })
    }

    @Test
    fun aFinishedCallShowsItsResultAtItsReturnStepAndNotBefore() {
        val node = tree.nodes[4] // the first fib(1)
        val before = tree.at(node.returnedAt!! - 1).rows.first { it.node == 4 }
        assertEquals(null, before.result)
        assertEquals(false, before.finished)
        val at = tree.at(node.returnedAt!!).rows.first { it.node == 4 }
        assertEquals("1", at.result)
        assertEquals(true, at.finished)
        // Stepping back takes the result away again.
        assertEquals(null, tree.at(node.returnedAt!! - 1).rows.first { it.node == 4 }.result)
    }

    @Test
    fun theWayToTheExecutingCallIsMarkedAndNothingElseIs() {
        val state = tree.at(tree.nodes[10].calledAt)
        assertEquals(listOf(0, 10), state.rows.filter { it.onPath }.map { it.node })
        assertEquals(listOf(10), state.rows.filter { it.active }.map { it.node })
        assertEquals(state.rows.indexOfFirst { it.node == 10 }, state.activeRow)
    }

    @Test
    fun finishedSubtreesMoreThanTwoLevelsBelowThePathFold() {
        // The second fib(3) has just been called: the path is fib(5), fib(3). The whole of fib(4) is finished.
        val state = tree.at(tree.nodes[10].calledAt)
        val shown = state.rows.map { it.node }
        // fib(4), fib(3) and the second fib(2) are within two levels of the path. The first fib(2) is three levels
        // down and has calls: it folds, with its two calls hidden. Its sibling fib(1) has none, so it stays.
        assertEquals(listOf(0, 1, 2, 3, 6, 7, 8, 9, 10), shown)
        val folded = state.rows.first { it.node == 3 }
        assertTrue(folded.collapsed)
        assertEquals(2, folded.hidden)
        assertEquals(1, state.rows.count { it.collapsed })
        assertEquals(11, state.callsSoFar)
    }

    @Test
    fun aTapFoldsAFoldedSubtreeOpenAndAnOpenOneShut() {
        val at = tree.nodes[10].calledAt
        val opened = tree.at(at, toggled = setOf(3))
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10), opened.rows.map { it.node })
        assertTrue(opened.rows.none { it.collapsed })
        // A call the rule left open can be folded: fib(4) hides its eight calls.
        val shut = tree.at(at, toggled = setOf(1))
        assertEquals(listOf(0, 1, 10), shut.rows.map { it.node })
        assertEquals(8, shut.rows[1].hidden)
        // A call with no calls under it has nothing to fold.
        assertEquals(tree.at(at).rows, tree.at(at, toggled = setOf(4)).rows)
        // Tapping twice is not tapping.
        assertEquals(tree.at(at).rows, tree.at(at, toggled = emptySet()).rows)
    }

    @Test
    fun whenNoCallIsExecutingTheWholeTreeIsShown() {
        // After the last call, main prints: nothing is folded by the rule, and all 15 calls are there.
        val last = tree.at(fib.steps.lastIndex)
        assertEquals(15, last.rows.size)
        assertEquals(-1, last.activeRow)
        assertTrue(last.rows.none { it.onPath || it.active || it.collapsed })
        assertTrue(last.rows.all { it.finished })
        assertEquals("5", last.rows.first().result)
        // Before the first call there is nothing yet.
        assertEquals(emptyList<CallRow>(), tree.at(0).rows)
    }

    @Test
    fun aRunThatReturnsFiveTimesIsAChainOfFiveCalls() {
        val factorial = buildCallTree(VizTestPrograms.runCatalog("TC-D09"), VizSpec.CallTree())
        assertEquals(listOf("factorial(5)", "factorial(4)", "factorial(3)", "factorial(2)", "factorial(1)"), factorial.nodes.map { it.label })
        assertEquals(listOf(0, 1, 2, 3, 4), factorial.nodes.map { it.depth })
        assertEquals(listOf("120", "24", "6", "2", "1"), factorial.nodes.map { it.result })
        assertTrue(factorial.nodes.all { it.tint == -1 })
    }

    @Test
    fun theFunctionOfTheSpecLimitsTheTreeToThatName() {
        assertEquals(15, buildCallTree(fib, VizSpec.CallTree("fib")).nodes.size)
        assertEquals(0, buildCallTree(fib, VizSpec.CallTree("other")).nodes.size)
        // f calls g and g calls f. With the name f, a call of f made by g hangs from the f that called g.
        val trace = VizTestPrograms.runFile(
            """
            public class Main {
                static int f(int n) {
                    if (n == 0) {
                        return 0;
                    }
                    return g(n - 1) + 1;
                }

                static int g(int n) {
                    return f(n);
                }

                public static void main(String[] args) {
                    System.out.println(f(2));
                }
            }
            """.trimIndent() + "\n",
        )
        val both = buildCallTree(trace, VizSpec.CallTree())
        assertEquals(listOf("f(2)", "g(1)", "f(1)", "g(0)", "f(0)"), both.nodes.map { it.label })
        assertEquals(listOf(0, 1, 2, 3, 4), both.nodes.map { it.depth })
        val onlyF = buildCallTree(trace, VizSpec.CallTree("f"))
        assertEquals(listOf("f(2)", "f(1)", "f(0)"), onlyF.nodes.map { it.label })
        assertEquals(listOf(0, 1, 2), onlyF.nodes.map { it.depth })
        assertEquals(listOf("2", "1", "0"), onlyF.nodes.map { it.result })
        // While g(0) runs, the executing call is inside f(1): the view marks f(1), the nearest call it shows.
        val state = onlyF.at(both.nodes[3].calledAt)
        assertEquals(listOf(0, 1), state.rows.filter { it.onPath }.map { it.node })
        assertEquals(1, state.rows.single { it.active }.node)
    }

    @Test
    fun aCallThatIsCutShortByAnExceptionIsFinishedWithNothingToShow() {
        val trace = VizTestPrograms.runFile(
            """
            public class Main {
                static int down(int n) {
                    return down(n - 1) + 1;
                }

                public static void main(String[] args) {
                    System.out.println(down(3));
                }
            }
            """.trimIndent() + "\n",
        )
        val tree = buildCallTree(trace, VizSpec.CallTree())
        // It never returns: the call depth limit stops it, and the frames are taken off one by one.
        assertTrue(tree.nodes.size >= 190)
        assertTrue(tree.nodes.all { it.returnedAt == null && it.result == null })
        assertTrue(tree.nodes.all { it.endedAt != null })
        val state = tree.at(trace.steps.lastIndex)
        assertTrue(state.rows.none { it.result != null })
        assertNotEquals(0, state.rows.size)
    }
}
