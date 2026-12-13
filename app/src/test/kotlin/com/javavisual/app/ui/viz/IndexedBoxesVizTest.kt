package com.javavisual.app.ui.viz

import com.javavisual.trace.Event
import com.javavisual.trace.Loc
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The index behind the indexed boxes (VISUALIZERS section 10), on real runs of catalog programs and a few small ones. */
class IndexedBoxesVizTest {
    private fun spec(vars: List<String>, pointers: List<String> = emptyList()) = VizSpec.IndexedBoxes(vars, pointers)

    private fun Trace.lastStepOfLine(line: Int, hit: Int = 1): Int = steps.filter { it.line == line }[hit - 1].index

    private fun Trace.firstStep(match: (com.javavisual.trace.Step) -> Boolean): Int = steps.first(match).index

    private fun texts(row: BoxRow) = row.cells.map { it.text }

    // ---- TC-G10: binary search ----

    private val search = VizTestPrograms.runCatalog("TC-G10")
    private val searchSpec = spec(listOf("a"), listOf("lo", "hi", "mid"))

    @Test
    fun binarySearchMarkersSitUnderTheBoxesTheirValuesName() {
        // After `int mid = (lo + hi) / 2;` the second time round: lo=4, hi=6, mid=5.
        val at = search.lastStepOfLine(9, hit = 2)
        val group = buildBoxes(search, at, searchSpec).groups.single()
        assertEquals(listOf("a"), group.names)
        assertEquals(listOf("2", "5", "8", "12", "16", "23", "38"), texts(group.rows.single()))
        assertEquals(listOf("lo" to 4, "hi" to 6, "mid" to 5), group.columnMarkers.map { it.name to it.at })
        assertTrue(group.columnMarkers.none { it.outOfRange })
    }

    @Test
    fun theComparedBoxIsOutlined() {
        // The check `a[mid] == target` reads the box mid names.
        val check = search.firstStep { it.line == 10 && it.index > search.lastStepOfLine(9, hit = 2) }
        val group = buildBoxes(search, check, searchSpec).groups.single()
        assertEquals(listOf(5), group.rows.single().cells.withIndex().filter { it.value.read }.map { it.index })
    }

    @Test
    fun markersMoveAsLoAndHiChange() {
        val first = buildBoxes(search, search.lastStepOfLine(9, hit = 1), searchSpec).groups.single()
        assertEquals(listOf(0, 6, 3), first.columnMarkers.map { it.at })
        val second = buildBoxes(search, search.lastStepOfLine(9, hit = 2), searchSpec).groups.single()
        assertEquals(listOf(4, 6, 5), second.columnMarkers.map { it.at })
    }

    @Test
    fun beforeAVariableExistsItHasNoMarker() {
        val start = buildBoxes(search, 0, searchSpec)
        assertTrue(start.groups.isEmpty())
        val afterArray = buildBoxes(search, search.lastStepOfLine(3), searchSpec).groups.single()
        assertEquals(emptyList<BoxMarker>(), afterArray.columnMarkers)
    }

    // ---- TC-G04: a method changes the caller's array ----

    private val passed = VizTestPrograms.runCatalog("TC-G04")

    @Test
    fun theCallerSeesTheCalleesWrite() {
        val end = passed.steps.last().index
        val group = buildBoxes(passed, end, spec(listOf("data"))).groups.single()
        assertEquals(listOf("100", "2", "3"), texts(group.rows.single()))
    }

    @Test
    fun aVariableInTheCallerIsFoundFromTheCalleesFrame() {
        // Inside setFirst the array is `arr`; `data` is the caller's name for it. Both resolve to the same row.
        val inside = passed.lastStepOfLine(3)
        val group = buildBoxes(passed, inside, spec(listOf("arr", "data"))).groups.single()
        assertEquals(listOf("arr", "data"), group.names)
        assertEquals(listOf("100", "2", "3"), texts(group.rows.single()))
        assertTrue(group.rows.single().cells[0].written)
    }

    @Test
    fun afterReplaceTheCallersArrayIsNotTheCalleesNewOne() {
        val inside = passed.lastStepOfLine(7)
        val groups = buildBoxes(passed, inside, spec(listOf("arr", "data"))).groups
        assertEquals(listOf(listOf("arr"), listOf("data")), groups.map { it.names })
        assertEquals(listOf("-1", "-1", "-1"), texts(groups[0].rows.single()))
        assertEquals(listOf("100", "2", "3"), texts(groups[1].rows.single()))
    }

    // ---- TC-G05: past the end ----

    private val pastEnd = VizTestPrograms.runCatalog("TC-G05")

    @Test
    fun aMarkerOutsideTheArraySitsJustPastTheEnd() {
        val last = pastEnd.steps.last()
        assertTrue(last.event is Event.Unwind || last.event is Event.Throw)
        // The throw happens at i = 3, which is not a valid index of a 3-element array.
        val group = buildBoxes(pastEnd, last.index, spec(listOf("a"), listOf("i"))).groups.single()
        val marker = group.columnMarkers.single()
        assertEquals("i", marker.name)
        assertEquals(3, marker.value)
        assertEquals(3, marker.at)
        assertTrue(marker.outOfRange)
    }

    @Test
    fun aNegativeValueIsAlsoPastTheEnd() {
        val trace = VizTestPrograms.run("int[] a = {1, 2};\nint i = -1;")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("a"), listOf("i"))).groups.single()
        assertEquals(BoxMarker("i", -1, 2, true), group.columnMarkers.single())
    }

    // ---- Aliases ----

    @Test
    fun twoVariablesHoldingOneArrayAreOneRowWithBothNames() {
        val trace = VizTestPrograms.runCatalog("TC-G03")
        val at = trace.lastStepOfLine(7)
        val groups = buildBoxes(trace, at, spec(listOf("a", "b"))).groups
        assertEquals(1, groups.size)
        assertEquals(listOf("a", "b"), groups[0].names)
        assertEquals(listOf("99", "2", "3"), texts(groups[0].rows.single()))
        // After `b = new int[]{7};` they are two rows.
        val later = buildBoxes(trace, trace.lastStepOfLine(13), spec(listOf("a", "b"))).groups
        assertEquals(listOf(listOf("a"), listOf("b")), later.map { it.names })
    }

    @Test
    fun aNullVariableIsANoteNotARow() {
        val trace = VizTestPrograms.run("int[] a = null;")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("a"))).groups.single()
        assertEquals(NULL_NOTE, group.rows.single().note)
        assertTrue(group.rows.single().cells.isEmpty())
    }

    // ---- 2D ----

    @Test
    fun aTwoDimensionalArrayIsOneRowOfBoxesPerInnerArray() {
        val trace = VizTestPrograms.run("int[][] m = {{1, 2, 3}, {4, 5, 6}};\nint r = 1;\nint c = 2;")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("m"), listOf("r", "c"))).groups.single()
        assertTrue(group.twoD)
        assertEquals(listOf(listOf("1", "2", "3"), listOf("4", "5", "6")), group.rows.map { texts(it) })
        // The first pointer named is the row, the second the column.
        assertEquals(listOf("r" to 1), group.rowMarkers.map { it.name to it.at })
        assertEquals(listOf("c" to 2), group.columnMarkers.map { it.name to it.at })
    }

    @Test
    fun aJaggedArrayKeepsEachRowsOwnLength() {
        val trace = VizTestPrograms.run("int[][] j = new int[3][];\nj[0] = new int[1];\nj[2] = new int[]{7, 8, 9};")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("j"))).groups.single()
        assertEquals(listOf(listOf("0"), emptyList(), listOf("7", "8", "9")), group.rows.map { texts(it) })
        assertEquals(listOf(null, NULL_NOTE, null), group.rows.map { it.note })
    }

    @Test
    fun aRowPointerPastTheLastRowIsPastTheEnd() {
        val trace = VizTestPrograms.run("int[][] m = new int[2][2];\nint r = 2;\nint c = 0;")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("m"), listOf("r", "c"))).groups.single()
        assertEquals(BoxMarker("r", 2, 2, true), group.rowMarkers.single())
        assertFalse(group.columnMarkers.single().outOfRange)
    }

    // ---- Writes and reads ----

    @Test
    fun theBoxTheStepWroteIsMarkedWritten() {
        val trace = VizTestPrograms.run("int[] a = new int[3];\na[1] = 5;")
        val step = trace.steps.first { it.event is Event.Assign }
        val group = buildBoxes(trace, step.index, spec(listOf("a"))).groups.single()
        assertEquals(listOf(false, true, false), group.rows.single().cells.map { it.written })
        // On the step after, nothing is.
        val after = buildBoxes(trace, step.index + 1, spec(listOf("a"))).groups.single()
        assertTrue(after.rows.single().cells.none { it.written })
    }

    @Test
    fun sortChangesEveryBox() {
        val trace = VizTestPrograms.run("import java.util.Arrays;".let { "" } + "int[] a = {3, 1, 2};\njava.util.Arrays.sort(a);")
        val step = trace.steps.first { it.event is Event.Op }
        val group = buildBoxes(trace, step.index, spec(listOf("a"))).groups.single()
        assertEquals(listOf("1", "2", "3"), texts(group.rows.single()))
        assertTrue(group.rows.single().cells.all { it.written })
    }

    @Test
    fun forEachReadsTheElementItCopies() {
        val trace = VizTestPrograms.run("int[] a = {10, 20};\nfor (int x : a) { }")
        val declares = trace.steps.filter { it.event is Event.Declare }.drop(1)
        val reads = declares.map { step ->
            buildBoxes(trace, step.index, spec(listOf("a"))).groups.single().rows.single().cells.withIndex().filter { it.value.read }.map { it.index }
        }
        assertEquals(listOf(listOf(0), listOf(1)), reads)
    }

    // ---- The swap ----

    private val swap = VizTestPrograms.runCatalog("TC-G07")

    @Test
    fun aSwapThroughATemporaryMakesTheSecondValueCrossFromTheFirstBox() {
        val writes = swap.steps.filter { (it.event as? Event.Assign)?.loc is Loc.Element }
        assertEquals(2, writes.size)
        // `arr[i] = arr[j];` reads box j and writes box i: the value flies from j to i.
        val first = buildBoxes(swap, writes[0].index, spec(listOf("arr"))).groups.single()
        assertEquals(0, first.flyTo?.second)
        assertEquals(1, first.flyFrom?.second)
        // `arr[j] = t;` reads no box, but the box before held t's value: it is the other half of the swap.
        val second = buildBoxes(swap, writes[1].index, spec(listOf("arr"))).groups.single()
        assertEquals(1, second.flyTo?.second)
        assertEquals(0, second.flyFrom?.second)
    }

    @Test
    fun aStepThatIsNotACopyHasNoFlight() {
        val trace = VizTestPrograms.run("int[] a = new int[3];\na[1] = 5;")
        val step = trace.steps.first { it.event is Event.Assign }
        val group = buildBoxes(trace, step.index, spec(listOf("a"))).groups.single()
        assertNull(group.flyFrom)
        assertNotNull(group.flyTo)
    }

    // ---- Strings and lists ----

    @Test
    fun aStringIsARowOfCharacterBoxes() {
        val trace = VizTestPrograms.run("String s = \"hey\";")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("s"))).groups.single()
        assertEquals(listOf("h", "e", "y"), texts(group.rows.single()))
    }
}
