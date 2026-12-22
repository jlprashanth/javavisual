package com.javavisual.app.ui.viz

import com.javavisual.app.lang.buildRegistry
import com.javavisual.trace.Event
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Loc
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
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
        assertTrue(marker.error)
    }

    // ---- Fix-up C: a marker past the end is an error only on a step that really reaches outside ----

    /** The markers past the end at every step, as (step line, name, error). */
    private fun Trace.pastEnd(spec: VizSpec.IndexedBoxes): List<Triple<Int, String, Boolean>> =
        steps.flatMap { step ->
            buildBoxes(this, step.index, spec).groups.flatMap { it.columnMarkers + it.rowMarkers }
                .filter { it.outOfRange }.map { Triple(step.index, it.name, it.error) }
        }

    private fun Trace.errorNames(at: Int, spec: VizSpec.IndexedBoxes): List<String> =
        buildBoxes(this, at, spec).groups.flatMap { it.columnMarkers + it.rowMarkers }.filter { it.error }.map { it.name }

    @Test
    fun aLoopThatJustEndsLeavesItsMarkerPastTheEndWithoutAnError() {
        val trace = VizTestPrograms.run("int[] a = {1, 2, 3};\nint s = 0;\nint i = 0;\nwhile (i < a.length) {\n    s += a[i];\n    i++;\n}")
        val past = trace.pastEnd(spec(listOf("a"), listOf("i")))
        assertTrue(past.isNotEmpty())
        assertTrue(past.none { it.third })
    }

    @Test
    fun everyStepOfAnIndexCrashIsAnErrorAndOnlyForTheNameThatReads() {
        val trace = VizTestPrograms.run("int[] a = {1, 2, 3};\nint i = 3;\nint j = 5;\nint x = a[j];")
        val spec = spec(listOf("a"), listOf("i", "j"))
        val crash = trace.steps.filter { it.event is Event.Throw || it.event is Event.Unwind }.map { it.index }
        assertEquals(2, crash.size)
        for (at in crash) assertEquals(listOf("j"), trace.errorNames(at, spec))
        // Before the crash both are past the end and neither is an error.
        assertEquals(emptyList<String>(), trace.errorNames(crash.first() - 1, spec))
    }

    @Test
    fun aListATextAndASubstringOutsideAreErrorsToo() {
        val cases = listOf(
            "java.util.List<Integer> a = new java.util.ArrayList<>();\nint i = 2;\nint x = a.get(i);",
            "String a = \"ab\";\nint i = 2;\nchar c = a.charAt(i);",
            "String a = \"ab\";\nint i = 3;\nString t = a.substring(i);",
            "int[] a = new int[2];\nint i = -1;\na[i] = 4;",
            "int[] a = new int[2];\nint i = 1;\na[i + 1]++;\n",
        )
        for (code in cases.dropLast(1)) {
            val trace = VizTestPrograms.run(code)
            assertEquals(code, listOf("i"), trace.errorNames(trace.steps.last().index, spec(listOf("a"), listOf("i"))))
        }
        // `i` itself names a box that is there: nothing is past the end, so nothing is red.
        val inRange = VizTestPrograms.run(cases.last())
        assertEquals(emptyList<String>(), inRange.errorNames(inRange.steps.last().index, spec(listOf("a"), listOf("i"))))
    }

    @Test
    fun afterTheCatchNothingReachesOutsideAnyMore() {
        val trace = VizTestPrograms.run(
            "int[] a = {1};\nint i = 1;\ntry {\n    a[i] = 2;\n} catch (ArrayIndexOutOfBoundsException e) {\n    i = 1;\n}",
        )
        val spec = spec(listOf("a"), listOf("i"))
        val thrown = trace.steps.first { it.event is Event.Throw }.index
        assertEquals(listOf("i"), trace.errorNames(thrown, spec))
        for (step in trace.steps.drop(thrown + 1)) assertEquals(emptyList<String>(), trace.errorNames(step.index, spec))
    }

    @Test
    fun inTypeScriptAReadOfABoxThatIsNotThereIsAnErrorAndALoopThatEndsIsNot() {
        val source = "const a: number[] = [1, 2];\nlet i = 0;\nwhile (i < a.length) {\n  i++;\n}\nconst x = a[i];\nconsole.log(x);\n"
        val trace = when (val result = buildRegistry().get(LanguageId.TYPESCRIPT).run(RunRequest(source))) {
            is RunResult.Ran -> result.trace
            is RunResult.Rejected -> throw AssertionError("rejected: ${result.diagnostics}")
        }
        val spec = spec(listOf("a"), listOf("i"))
        val read = trace.steps.single { it.line == 6 && it.event is Event.Declare }.index
        assertEquals(listOf("i"), trace.errorNames(read, spec))
        // `i` is past the end from the last `i++` on, and only the read is an error.
        assertEquals(listOf(read), trace.pastEnd(spec).filter { it.third }.map { it.first })
        assertTrue(trace.pastEnd(spec).size > 1)
    }

    @Test
    fun inAGridOnlyTheMarkerThatReadsOutsideIsAnError() {
        val ended = VizTestPrograms.run("int[][] g = new int[2][3];\nint r = 0;\nint c = 0;\nwhile (c < 3) {\n    g[r][c] = 1;\n    c++;\n}")
        val spec = spec(listOf("g"), listOf("r", "c"))
        assertTrue(ended.pastEnd(spec).isNotEmpty())
        assertTrue(ended.pastEnd(spec).none { it.third })
        val column = VizTestPrograms.run("int[][] g = new int[2][3];\nint r = 0;\nint c = 3;\nint x = g[r][c];")
        assertEquals(listOf("c"), column.errorNames(column.steps.last().index, spec))
        val row = VizTestPrograms.run("int[][] g = new int[2][3];\nint r = 2;\nint c = 0;\nint x = g[r][c];")
        assertEquals(listOf("r"), row.errorNames(row.steps.last().index, spec))
    }

    @Test
    fun aNegativeValueIsAlsoPastTheEnd() {
        val trace = VizTestPrograms.run("int[] a = {1, 2};\nint i = -1;")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("a"), listOf("i"))).groups.single()
        assertEquals(BoxMarker("i", -1, 2, true), group.columnMarkers.single())
    }

    // ---- Fix-up A: a pointer belongs to the arrays it indexes ----

    @Test
    fun aPointerIsDrawnOnlyUnderTheArrayItIndexes() {
        val trace = VizTestPrograms.run("int[] a = {1, 2, 3, 4};\nint[] b = {7, 8};\nint i = 3;\nint j = 1;\nint x = a[i] + b[j];")
        val groups = buildBoxes(trace, trace.steps.last().index, spec(listOf("a", "b"), listOf("i", "j"))).groups
        assertEquals(listOf("i"), groups[0].columnMarkers.map { it.name })
        assertEquals(listOf("j"), groups[1].columnMarkers.map { it.name })
        // Never past the end: `i = 3` is not drawn under the two boxes of `b`.
        assertTrue(groups.all { g -> g.columnMarkers.none { it.outOfRange } })
    }

    @Test
    fun aNameThatIndexesAnotherArrayIsNotAPointerOfThisOneEvenInsideACall() {
        val trace = VizTestPrograms.run("String s = \"abc\";\nint[] count = new int[3];\nint i = 1;\ncount[s.charAt(i) - 'a']++;")
        val groups = buildBoxes(trace, trace.steps.last().index, spec(listOf("s", "count"), listOf("i"))).groups
        assertEquals(listOf("i"), groups[0].columnMarkers.map { it.name })
        assertEquals(emptyList<String>(), groups[1].columnMarkers.map { it.name })
    }

    @Test
    fun inAMatrixTheRowIsTheNameInTheFirstSubscriptOfEachGrid() {
        // Day 95: in `t[c][r] = g[r][c]` the name `c` is a row of `t` and a column of `g`.
        val trace = VizTestPrograms.run(
            "int[][] g = {{1, 2, 3}, {4, 5, 6}};\nint[][] t = new int[2][3];\nint r = 1;\nint c = 2;\nif (r > 5) {\n    t[c][r] = g[r][c];\n}",
        )
        val groups = buildBoxes(trace, trace.steps.last().index, spec(listOf("g", "t"), listOf("r", "c"))).groups
        val (g, t) = groups
        assertEquals(listOf("r"), g.rowMarkers.map { it.name })
        assertEquals(listOf("c"), g.columnMarkers.map { it.name })
        assertEquals(listOf("c"), t.rowMarkers.map { it.name })
        assertEquals(listOf("r"), t.columnMarkers.map { it.name })
        // `c = 2` is a row index of `t`, which has rows 0 and 1: it sits past the end, and no step reads there.
        assertTrue(t.rowMarkers.single().outOfRange)
        assertFalse(t.rowMarkers.single().error)
    }

    @Test
    fun aNameTheProgramNeverUsesAsAnIndexStaysWhereTheLessonPutIt() {
        // Binary search: `lo` and `hi` are never subscripts, `mid` is.
        val last = search.steps.last().index
        val markers = buildBoxes(search, search.lastStepOfLine(9, hit = 1), searchSpec).groups.single().columnMarkers
        assertEquals(listOf("lo", "hi", "mid"), markers.map { it.name })
        assertTrue(last > 0)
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

    // ---- TC-H06 and the builders (J7, M34) ----

    @Test
    fun theWordIsRowOfCharacterBoxesWithIMovingAlongIt() {
        val vowels = VizTestPrograms.runCatalog("TC-H06")
        val spec = spec(listOf("word"), listOf("i"))
        // `char c = word.charAt(i);` is line 6; its Declare is the step after the check. i is 0, then 1, then 2.
        val at = vowels.steps.filter { it.line == 6 }.map { it.index }
        val first = buildBoxes(vowels, at[0], spec).groups.single()
        assertEquals(listOf("e", "d", "u", "c", "a", "t", "i", "o", "n"), texts(first.rows.single()))
        assertEquals(listOf(0), first.columnMarkers.map { it.at })
        assertEquals(listOf(1), buildBoxes(vowels, at[1], spec).groups.single().columnMarkers.map { it.at })
        assertEquals(listOf(2), buildBoxes(vowels, at[2], spec).groups.single().columnMarkers.map { it.at })
        // After the loop `i` has gone out of scope, so there is no marker; the word is still there.
        val last = buildBoxes(vowels, vowels.steps.last { it.line == 12 }.index, spec).groups.single()
        assertEquals(9, last.rows.single().cells.size)
        assertEquals(emptyList<BoxMarker>(), last.columnMarkers)
    }

    @Test
    fun aBuilderIsBoxesAndTheCharactersACallChangedFlash() {
        val trace = VizTestPrograms.run(
            "StringBuilder sb = new StringBuilder(\"abc\");\nsb.append(\"d\");\nsb.insert(0, \"X\");\nsb.setCharAt(1, 'Z');\nsb.reverse();\nsb.deleteCharAt(0);",
        )
        val ops = trace.steps.filter { it.event is Event.Op }
        fun row(i: Int) = buildBoxes(trace, ops[i].index, spec(listOf("sb"))).groups.single().rows.single()
        assertEquals(listOf("a", "b", "c", "d"), texts(row(0)))
        assertEquals(listOf(3), row(0).cells.withIndex().filter { it.value.written }.map { it.index })
        assertEquals(listOf("X", "a", "b", "c", "d"), texts(row(1)))
        assertEquals(listOf(0), row(1).cells.withIndex().filter { it.value.written }.map { it.index })
        assertEquals(listOf("X", "Z", "b", "c", "d"), texts(row(2)))
        assertEquals(listOf(1), row(2).cells.withIndex().filter { it.value.written }.map { it.index })
        // reverse: from the first box that changed to the last, here all five.
        assertEquals(listOf("d", "c", "b", "Z", "X"), texts(row(3)))
        assertEquals(listOf(0, 1, 2, 3, 4), row(3).cells.withIndex().filter { it.value.written }.map { it.index })
        // deleteCharAt: nothing is new, so nothing flashes.
        assertEquals(listOf("c", "b", "Z", "X"), texts(row(4)))
        assertTrue(row(4).cells.none { it.written })
    }

    @Test
    fun twoVariablesOfOneBuilderAreOneRow() {
        val trace = VizTestPrograms.run("StringBuilder a = new StringBuilder(\"hi\");\nStringBuilder b = a;\nb.append(\"!\");\nStringBuilder c = new StringBuilder(\"hi!\");")
        val group = buildBoxes(trace, trace.steps.last().index, spec(listOf("a", "b", "c"))).groups
        assertEquals(listOf(listOf("a", "b"), listOf("c")), group.map { it.names })
        assertEquals(listOf("h", "i", "!"), texts(group[0].rows.single()))
    }

    @Test
    fun changedCharactersAreWhatIsLeftWhenTheSharedEndsAreTakenAway() {
        assertEquals(3..3, changedChars("abc", "abcd"))
        assertEquals(0..0, changedChars("abc", "Xabc"))
        assertEquals(1..1, changedChars("abc", "aZc"))
        assertEquals(0..2, changedChars("abc", "cba"))
        assertTrue(changedChars("abc", "abc").isEmpty())
        assertTrue(changedChars(null, "abc").isEmpty())
        assertTrue(changedChars("abcd", "abd").isEmpty())
        // The same letter twice: the new one is the last box, not the first.
        assertEquals(2..2, changedChars("aa", "aaa"))
    }
}
