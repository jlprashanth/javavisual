package com.javavisual.app.ui.viz

import androidx.compose.ui.geometry.Rect
import com.javavisual.trace.Event
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The index behind the character grid (VISUALIZERS section 6), and the helpers the drawn grids share. */
class CharGridVizTest {
    @Test
    fun everyCharacterHasACellAndALineEndSitsAfterTheLastCharacterOfItsLine() {
        val index = buildCharGrid("ab\n\ncd")
        assertEquals(CharCell(0, 0), index.cellOf(0))
        assertEquals(CharCell(0, 1), index.cellOf(1))
        assertEquals(CharCell(0, 2), index.cellOf(2)) // the first line end
        assertEquals(CharCell(1, 0), index.cellOf(3)) // the empty line's own line end
        assertEquals(CharCell(2, 0), index.cellOf(4))
        assertEquals(CharCell(2, 2), index.cellOf(6)) // where the next character will go
        assertEquals(listOf(0, 3, 4), (0..2).map { index.lineStart(it) })
        assertEquals(listOf(2, 3, 6), (0..2).map { index.lineEnd(it) })
    }

    /** Input mode: where typing goes after a tap on a cell. */
    @Test
    fun aTapMovesTheCursorToThatCellOrToTheEndOfItsLine() {
        val index = buildCharGrid("ab\n\ncd")
        assertEquals(0, index.offsetAt(0, 0))
        assertEquals(1, index.offsetAt(0, 1))
        // Past the end of a line: its end. Below the last line: the last line.
        assertEquals(2, index.offsetAt(0, 9))
        assertEquals(3, index.offsetAt(1, 4))
        assertEquals(5, index.offsetAt(2, 1))
        assertEquals(6, index.offsetAt(7, 7))
        assertEquals(0, index.offsetAt(-1, -1))
        assertEquals(0, buildCharGrid("").offsetAt(3, 3))
    }

    @Test
    fun theGridIsAsLargeAsTheOutputSoFarNeeds() {
        val index = buildCharGrid("ab\n\ncd")
        // Nothing printed: one cell, for the cursor.
        assertEquals(1 to 1, index.rowsAt(0) to index.colsAt(0))
        assertEquals(1 to 3, index.rowsAt(2) to index.colsAt(2))
        // After the first line end the cursor is at the start of row 2.
        assertEquals(2 to 3, index.rowsAt(3) to index.colsAt(3))
        assertEquals(3 to 3, index.rowsAt(6) to index.colsAt(6))

        val ended = buildCharGrid("a\n")
        assertEquals(CharCell(1, 0), ended.cellOf(2))
        assertEquals(2 to 2, ended.rowsAt(2) to ended.colsAt(2))
        val empty = buildCharGrid("")
        assertEquals(CharCell(0, 0), empty.cellOf(0))
        assertEquals(1 to 1, empty.rowsAt(0) to empty.colsAt(0))
    }

    @Test
    fun theHighlightedPartIsWhatTheCurrentStepPrinted() {
        val trace = VizTestPrograms.run(VizTestPrograms.TRIANGLE)
        assertEquals("*\n**\n***\n", trace.stdout)
        assertEquals(CharGridState(0, 0), charGridAt(trace, 0))
        // Step 6 prints the first star, step 7 (j++) prints nothing, step 9 ends the line.
        assertEquals(Event.Print("*"), trace.steps[6].event)
        assertEquals(CharGridState(shown = 1, freshFrom = 0), charGridAt(trace, 6))
        assertEquals(CharGridState(shown = 1, freshFrom = 1), charGridAt(trace, 7))
        assertEquals(CharGridState(shown = 2, freshFrom = 1), charGridAt(trace, 9))
        assertEquals(CharGridState(9, 9), charGridAt(trace, trace.steps.lastIndex))

        // The cursor after step 9 is at the start of the second row.
        val index = buildCharGrid(trace.stdout)
        assertEquals(CharCell(1, 0), index.cellOf(charGridAt(trace, 9).shown))
        // Leading spaces are cells like any other.
        val spaces = buildCharGrid("  *\n **\n")
        assertEquals(CharCell(0, 2), spaces.cellOf(2))
        assertEquals(' ', spaces.text[spaces.lineStart(1)])
    }

    @Test
    fun compareModeFindsTheFirstCellThatDiffers() {
        assertNull(firstDifference("*\n**\n", "*\n**\n"))
        assertNull(firstDifference("", ""))
        assertEquals(2, firstDifference("abc", "abd"))
        // One text is the start of the other: the difference is the cell after the shorter one.
        assertEquals(2, firstDifference("ab", "abc"))
        assertEquals(1, firstDifference("a\n", "a"))
        assertEquals(0, firstDifference("", "x"))
        // The same offset can be a different cell in the two grids.
        val expected = buildCharGrid("1\n22\n")
        val actual = buildCharGrid("1 22\n")
        val at = firstDifference(expected.text, actual.text)!!
        assertEquals(1, at)
        assertEquals(CharCell(0, 1), expected.cellOf(at))
        assertEquals(CharCell(0, 1), actual.cellOf(at))
        assertEquals(CharCell(1, 0), expected.cellOf(at + 1))
        assertEquals(CharCell(0, 2), actual.cellOf(at + 1))
    }

    @Test
    fun compareModeOutlinesTheCellItIsGivenOrTheFirstThatDiffers() {
        // The tests do not count blanks at the end of a line: for them these two first differ
        // in line 2, position 1. As plain texts they differ earlier, at the blank after the 1.
        val expected = buildCharGrid("1 \n1 2 \n")
        val actual = buildCharGrid("1\n2 1\n")
        assertEquals(CharCell(1, 0) to CharCell(1, 0), compareMarks(expected, actual, line = 2, column = 1))
        assertEquals(CharCell(0, 1) to CharCell(0, 1), compareMarks(expected, actual, line = 0, column = 0))
        // A cell may lie outside a text that ended too early; the grid grows to show it.
        val short = buildCharGrid("*\n")
        assertEquals(CharCell(3, 0), compareMarks(buildCharGrid("*\n**\n***\n****\n"), short, line = 4, column = 1).second)
        assertTrue(short.rowsAt(short.text.length) < 4)
        // The same texts: nothing to outline.
        assertEquals(null to null, compareMarks(expected, expected, 0, 0))
    }

    // ---- Shared helpers ----

    @Test
    fun lastAtOrBeforeIsABinarySearch() {
        val sorted = intArrayOf(3, 6, 6, 10)
        assertEquals(-1, lastAtOrBefore(sorted, 2))
        assertEquals(0, lastAtOrBefore(sorted, 3))
        assertEquals(0, lastAtOrBefore(sorted, 5))
        assertEquals(2, lastAtOrBefore(sorted, 6))
        assertEquals(3, lastAtOrBefore(sorted, 99))
        assertEquals(-1, lastAtOrBefore(intArrayOf(), 5))
    }

    @Test
    fun aDrawnGridScrollsOnlyAsFarAsItsContentGoes() {
        val pan = PanState()
        pan.fit(contentWidth = 300f, contentHeight = 80f, viewWidth = 100f, viewHeight = 100f)
        // A drag to the left moves the content left: the view goes right.
        assertEquals(-50f, pan.dragX(-50f))
        assertEquals(50f, pan.x)
        // Only 150 more pixels exist; the rest of the drag is not used.
        assertEquals(-150f, pan.dragX(-400f))
        assertEquals(200f, pan.x)
        assertEquals(30f, pan.dragX(30f))
        assertEquals(170f, pan.x)
        // The content is not as high as the view: nothing to scroll.
        assertEquals(0f, pan.dragY(-40f))
        assertEquals(0f, pan.y)
        // Content that got smaller pulls the view back in.
        pan.fit(contentWidth = 150f, contentHeight = 80f, viewWidth = 100f, viewHeight = 100f)
        assertEquals(50f, pan.x)
    }

    @Test
    fun revealScrollsJustEnoughToShowACell() {
        val pan = PanState()
        pan.fit(contentWidth = 1000f, contentHeight = 1000f, viewWidth = 100f, viewHeight = 100f)
        // Already in view: nothing moves.
        pan.reveal(Rect(10f, 10f, 30f, 30f))
        assertEquals(0f to 0f, pan.x to pan.y)
        // To the right and below: its far edges come to the edge of the view.
        pan.reveal(Rect(180f, 240f, 200f, 260f))
        assertEquals(100f to 160f, pan.x to pan.y)
        // To the left and above: its near edges do.
        pan.reveal(Rect(40f, 20f, 60f, 40f))
        assertEquals(40f to 20f, pan.x to pan.y)
        // Never past the end of the content.
        pan.reveal(Rect(990f, 990f, 1100f, 1100f))
        assertEquals(900f to 900f, pan.x to pan.y)
    }
}
