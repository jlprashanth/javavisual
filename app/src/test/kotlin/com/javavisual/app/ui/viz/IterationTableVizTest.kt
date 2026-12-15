package com.javavisual.app.ui.viz

import com.javavisual.app.assetLessons
import com.javavisual.trace.brief
import com.javavisual.trace.viz.VizSpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The index behind the iteration table (VISUALIZERS section 4). */
class IterationTableVizTest {
    @Test
    fun theTableGrowsByOneRowPerRoundAndShrinksGoingBack() {
        // Start, i, sum, then per round: check, sum += i, i++; then the last check, println, End.
        val trace = VizTestPrograms.run(VizTestPrograms.WHILE_SUM)
        assertEquals(15, trace.steps.size)
        val index = buildIterationTable(trace, VizSpec.IterationTable(5, listOf("i", "sum")))

        assertEquals(listOf(0, 0, 0, 1, 1, 1, 2, 2, 2, 3, 3, 3, 3, 3, 3), trace.steps.indices.map { index.rowCount(it) })
        assertEquals(listOf(1, 2, 3), index.rows.map { it.round })
        assertTrue(index.rows.all { it.run == 1 })
        // Going back from step 6 to step 5 is one row fewer: nothing is remembered between steps.
        assertEquals(2, index.rowCount(6))
        assertEquals(1, index.rowCount(5))
    }

    @Test
    fun theCurrentRowFollowsTheBodyAndAFinishedRowKeepsItsLastValues() {
        val trace = VizTestPrograms.run(VizTestPrograms.WHILE_SUM)
        val index = buildIterationTable(trace, VizSpec.IterationTable(5, listOf("i", "sum")))

        // In a `while` loop `i++` is part of the body, so all three steps of a round are in its row.
        assertEquals(listOf(-1, -1, -1, 0, 0, 0, 1, 1, 1, 2, 2, 2, -1, -1, -1), trace.steps.indices.map { index.currentRow(it) })
        assertEquals(listOf("1", "0"), index.cells(trace, 0, 3))
        assertEquals(listOf("1", "1"), index.cells(trace, 0, 4))
        assertEquals(listOf("2", "1"), index.cells(trace, 0, 5))
        // Later steps do not touch a finished row.
        assertEquals(listOf("2", "1"), index.cells(trace, 0, 14))
        assertEquals(listOf("3", "3"), index.cells(trace, 1, 14))
        assertEquals(listOf("4", "6"), index.cells(trace, 2, 14))
        // Looked at from an earlier step, a row shows what it held then.
        assertEquals(listOf("2", "1"), index.cells(trace, 1, 6))
    }

    @Test
    fun theUpdateOfAForLoopAndTheLastCheckBelongToNoRow() {
        // Start, sum, i, then per round: check, sum += i, i++; then the last check, End.
        val trace = VizTestPrograms.run(VizTestPrograms.FOR_SUM)
        val index = buildIterationTable(trace, VizSpec.IterationTable(4, listOf("i", "sum")))
        assertEquals(11, trace.steps.size)

        assertEquals(listOf(-1, -1, -1, 0, 0, -1, 1, 1, -1, -1, -1), trace.steps.indices.map { index.currentRow(it) })
        // Step 5 is `i++`: i is 2 now, but row 1 still says what round 1 was like.
        assertEquals("Assign(i 1->2 ++)", trace.steps[5].event.brief(trace.steps[5].heap))
        assertEquals(listOf("1", "1"), index.cells(trace, 0, 5))
        assertEquals(1, index.rowCount(5))
        assertEquals(listOf("2", "3"), index.cells(trace, 1, 10))
        // The check that ends the loop would start round 3; it makes no row.
        assertEquals(2, index.rowCount(10))
    }

    @Test
    fun aLoopThatRunsAgainStartsANewGroupOfRows() {
        val trace = VizTestPrograms.run(VizTestPrograms.TRIANGLE)
        val index = buildIterationTable(trace, VizSpec.IterationTable(5, listOf("j")))
        // The inner loop runs three times: 1, 2 and 3 rounds.
        assertEquals(listOf(1 to 1, 2 to 1, 2 to 2, 3 to 1, 3 to 2, 3 to 3), index.rows.map { it.run to it.round })
        assertEquals(listOf(false, true, false, true, false, false), index.rows.indices.map { index.startsRun(it) })
        assertEquals(6, index.rowCount(trace.steps.lastIndex))
        assertEquals(listOf("2"), index.cells(trace, 2, trace.steps.lastIndex))
    }

    /** Day 84, Watch 2: `for (int x : pts)`. The check starts the round, and the next step declares `x`, on the same line. */
    @Test
    fun aForEachVariableIsShownOnTheStepThatDeclaresIt() = runBlocking {
        val watch = assetLessons().lesson("java-s06-l02").watch.single { it.id == "w2" }
        val trace = VizTestPrograms.runFile(watch.program.code.joinToString("\n") + "\n")
        val index = buildIterationTable(trace, VizSpec.IterationTable(5, listOf("x", "sum")))
        assertEquals("Condition", trace.steps[3].event::class.simpleName)
        assertEquals("Declare", trace.steps[4].event::class.simpleName)

        // Step 3 is the check: x does not exist yet. Step 4 declares it, and the row shows it at once.
        assertEquals(listOf("", "0"), index.cells(trace, 0, 3))
        assertEquals(listOf("4", "0"), index.cells(trace, 0, 4))
        assertEquals(0, index.currentRow(4))
        // The declaration adds no row of its own, and the body's step changes `sum` as before.
        assertEquals(1, index.rowCount(4))
        assertEquals(listOf("4", "4"), index.cells(trace, 0, 5))
        // Four values, four rows; the check that ends the loop makes none.
        assertEquals(listOf("4", "7", "2", "5"), index.rows.indices.map { index.cells(trace, it, trace.steps.lastIndex)[0] })
        assertEquals(4, index.rowCount(trace.steps.lastIndex))
        assertEquals(-1, index.currentRow(15))
    }

    @Test
    fun aColumnForAVariableThatDoesNotExistStaysEmpty() {
        val trace = VizTestPrograms.run(VizTestPrograms.WHILE_SUM)
        val index = buildIterationTable(trace, VizSpec.IterationTable(5, listOf("nothing", "sum")))
        assertEquals(listOf("", "6"), index.cells(trace, 2, 14))
        // A line with no loop gives an empty table, not a crash.
        val none = buildIterationTable(trace, VizSpec.IterationTable(99, listOf("i")))
        assertEquals(0, none.rowCount(14))
        assertTrue(none.rows.isEmpty())
    }
}
