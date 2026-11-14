package com.javavisual.app.ui.viz

import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The index behind the two-counter grid (VISUALIZERS section 5). */
class CounterGridVizTest {
    /*
     * The triangle, step by step:
     *  0 Start      1 n = 3      2 i = 1      3 i <= n
     *  4 j = 1      5 j <= i     6 print      7 j++       8 j <= i false   9 println   10 i++
     * 11 i <= n    12 j = 1     13 j <= i    14 print    15 j++    16 j <= i    17 print    18 j++
     * 19 j <= i false          20 println   21 i++      22 i <= n
     * 23 j = 1     24 check     25 print     26 j++      27 check  28 print     29 j++      30 check
     * 31 print     32 j++       33 j <= i false          34 println            35 i++
     * 36 i <= n false          37 End
     */
    private val trace = VizTestPrograms.run(VizTestPrograms.TRIANGLE)
    private val index = buildCounterGrid(trace, VizSpec.CounterGrid(4, 5))

    @Test
    fun theCountersAreTheVariablesOfTheTwoInitParts() {
        assertEquals(38, trace.steps.size)
        assertEquals("i", index.outerVar)
        assertEquals("j", index.innerVar)
        // Names given in the spec win.
        val named = buildCounterGrid(trace, VizSpec.CounterGrid(4, 5, outerVar = "n", innerVar = "i"))
        assertEquals("n", named.outerVar)
        assertEquals("i", named.innerVar)
    }

    @Test
    fun cellsFillInVisitingOrderAndMakeATriangle() {
        val end = index.stateAt(trace, trace.steps.lastIndex)
        assertEquals(3, end.rows)
        assertEquals(3, end.cols)
        assertEquals(
            mapOf(
                GridCell(1, 1) to 1,
                GridCell(2, 1) to 2,
                GridCell(2, 2) to 3,
                GridCell(3, 1) to 4,
                GridCell(3, 2) to 5,
                GridCell(3, 3) to 6,
            ),
            end.visited,
        )
        assertEquals(6, end.bodyRuns)
        // Headers name the counter, and a cell's number is marked, so neither reads as output.
        assertEquals(listOf("i = 1", "i = 2", "i = 3"), end.rowLabels)
        assertEquals(listOf("j = 1", "j = 2", "j = 3"), end.colLabels)
        assertEquals("#6", runLabel(end.visited.getValue(GridCell(3, 3))))
        assertNull(end.current)
    }

    @Test
    fun theGridShowsOnlyWhatHasHappenedAndShrinksGoingBack() {
        assertEquals(0, index.stateAt(trace, 2).rows)
        // The first outer check starts row 1; no inner body has run yet.
        val firstRow = index.stateAt(trace, 3)
        assertEquals(1, firstRow.rows)
        assertEquals(0, firstRow.cols)
        assertTrue(firstRow.visited.isEmpty())

        val firstCell = index.stateAt(trace, 6)
        assertEquals(mapOf(GridCell(1, 1) to 1), firstCell.visited)
        assertEquals(GridCell(1, 1), firstCell.current)
        assertEquals(1, firstCell.bodyRuns)
        // `j++` and the next check are not inside the body: no cell is current.
        assertNull(index.stateAt(trace, 7).current)
        assertNull(index.stateAt(trace, 8).current)

        val third = index.stateAt(trace, 17)
        assertEquals(2, third.rows)
        assertEquals(2, third.cols)
        assertEquals(GridCell(2, 2), third.current)
        assertEquals(3, third.bodyRuns)
        // One step back: the cell is not visited yet.
        val before = index.stateAt(trace, 16)
        assertEquals(2, before.bodyRuns)
        assertFalse(GridCell(2, 2) in before.visited)
        assertEquals(1, before.cols)
    }

    @Test
    fun eachChipShowsItsCounterAndTheLatestCheckOfItsLoop() {
        val atInnerCheck = index.stateAt(trace, 5)
        assertEquals(LoopChip("i", "1", "i <= n", "1 <= 3", true, justChanged = false), atInnerCheck.outer)
        assertEquals(LoopChip("j", "1", "j <= i", "1 <= 1", true, justChanged = false), atInnerCheck.inner)

        // Before a loop's first check its chip has no condition yet.
        val atInit = index.stateAt(trace, 2)
        assertEquals(LoopChip("i", "1", null, null, null, justChanged = true), atInit.outer)
        assertEquals(LoopChip("j", null, null, null, null, justChanged = false), atInit.inner)

        // `j++` changes the inner counter; the check after it is false.
        assertEquals(LoopChip("j", "2", "j <= i", "1 <= 1", true, justChanged = true), index.stateAt(trace, 7).inner)
        assertEquals(LoopChip("j", "2", "j <= i", "2 <= 1", false, justChanged = false), index.stateAt(trace, 8).inner)
        // After the inner loop j is gone, and the chip keeps the last check.
        assertEquals(LoopChip("j", null, "j <= i", "2 <= 1", false, justChanged = false), index.stateAt(trace, 9).inner)
        assertEquals(LoopChip("i", "2", "i <= n", "1 <= 3", true, justChanged = true), index.stateAt(trace, 10).outer)
        assertEquals(LoopChip("i", null, "i <= n", "4 <= 3", false, justChanged = false), index.stateAt(trace, 37).outer)
    }

    @Test
    fun aGridStartsAgainWhenTheOuterLoopRunsAgain() {
        // Line 3 runs the pair of loops on lines 4 and 5 twice.
        val twice = VizTestPrograms.run(
            "for (int k = 0; k < 2; k++) {\n    for (int i = 1; i <= 2; i++) {\n        for (int j = 1; j <= 2; j++) {\n            System.out.print(i * j);\n        }\n    }\n}",
        )
        val grid = buildCounterGrid(twice, VizSpec.CounterGrid(4, 5))
        val end = grid.stateAt(twice, twice.steps.lastIndex)
        assertEquals(4, end.bodyRuns)
        assertEquals(listOf(1, 2, 3, 4), end.visited.values.sorted())
        assertEquals(2 to 2, end.rows to end.cols)

        // The step that starts the second run of the loop on line 4: an empty grid.
        val secondStart = twice.steps.indexOfFirst { step -> step.frames.last().loops.any { it.loopLine == 4 && it.run == 2 } }
        assertTrue(secondStart > 0)
        assertEquals(4, grid.stateAt(twice, secondStart - 1).bodyRuns)
        val restarted = grid.stateAt(twice, secondStart)
        assertEquals(0, restarted.bodyRuns)
        assertEquals(0 to 0, restarted.rows to restarted.cols)
    }

    @Test
    fun columnHeadsFollowTheLatestRoundWhenTheInnerCounterDoesNotStartAtTheSameValue() {
        val shifted = VizTestPrograms.run(
            "int n = 2;\nfor (int i = 1; i <= n; i++) {\n    for (int j = i; j <= n; j++) {\n        System.out.print(j);\n    }\n}",
        )
        val grid = buildCounterGrid(shifted, VizSpec.CounterGrid(4, 5))
        // Row 1 runs j = 1 and j = 2: two inner rounds.
        val firstRowDone = shifted.steps.indexOfFirst { it.outLen == 2 }
        assertEquals(listOf("j = 1", "j = 2"), grid.stateAt(shifted, firstRowDone).colLabels)
        // Row 2 starts at j = 2: that is inner round 1 now, so column 1 is headed 2.
        val end = grid.stateAt(shifted, shifted.steps.lastIndex)
        assertEquals(listOf("j = 2", "j = 2"), end.colLabels)
        assertEquals(mapOf(GridCell(1, 1) to 1, GridCell(1, 2) to 2, GridCell(2, 1) to 3), end.visited)
    }

    @Test
    fun loopsWithoutAnInitPartAreHeadedByRoundNumbers() {
        // Line 4 is the outer `while`, line 6 the inner one.
        val whiles = VizTestPrograms.run(
            "int a = 10;\nwhile (a < 30) {\n    int b = 5;\n    while (b < 7) {\n        b++;\n    }\n    a += 10;\n}",
        )
        val grid = buildCounterGrid(whiles, VizSpec.CounterGrid(4, 6))
        assertNull(grid.outerVar)
        assertNull(grid.innerVar)
        val end = grid.stateAt(whiles, whiles.steps.lastIndex)
        assertEquals(listOf("1", "2"), end.rowLabels)
        assertEquals(listOf("1", "2"), end.colLabels)
        assertEquals(4, end.bodyRuns)
        assertEquals(LoopChip(null, null, "a < 30", "30 < 30", false, justChanged = false), end.outer)

        // With the counters named, the heads are their values.
        val named = buildCounterGrid(whiles, VizSpec.CounterGrid(4, 6, outerVar = "a", innerVar = "b"))
        val namedEnd = named.stateAt(whiles, whiles.steps.lastIndex)
        assertEquals(listOf("a = 10", "a = 20"), namedEnd.rowLabels)
        assertEquals(listOf("b = 5", "b = 6"), namedEnd.colLabels)
    }

    @Test
    fun linesThatAreNotANestedPairGiveAnEmptyGrid() {
        val none = buildCounterGrid(trace, VizSpec.CounterGrid(40, 50)).stateAt(trace, trace.steps.lastIndex)
        assertEquals(0 to 0, none.rows to none.cols)
        assertEquals(0, none.bodyRuns)
    }
}
