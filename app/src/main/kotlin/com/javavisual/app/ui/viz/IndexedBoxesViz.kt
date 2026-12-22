package com.javavisual.app.ui.viz

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.ArrayObj
import com.javavisual.trace.BuilderObj
import com.javavisual.trace.Event
import com.javavisual.trace.HeapId
import com.javavisual.trace.HeapObject
import com.javavisual.trace.Loc
import com.javavisual.trace.SeqObj
import com.javavisual.trace.Span
import com.javavisual.trace.Step
import com.javavisual.trace.TextObj
import com.javavisual.trace.Trace
import com.javavisual.trace.Value
import com.javavisual.trace.show
import com.javavisual.trace.viz.IndexUse
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** One box. [written]: the current step wrote it. [read]: the current step read it. */
internal data class BoxCell(val text: String, val written: Boolean, val read: Boolean)

/**
 * A pointer variable (`i`, `lo`) at the box its value names. A value outside the array puts the marker
 * just past the end ([at] is the length) and [outOfRange] is true. [error] is true only when the current step really
 * reads or writes outside the array with this name; a loop that has just ended leaves its marker past the end without it.
 */
internal data class BoxMarker(val name: String, val value: Int, val at: Int, val outOfRange: Boolean, val error: Boolean = false)

/** One row of boxes: an array, a string, a builder or a list; or the note for a `null`. [note] is set instead of cells then. */
internal data class BoxRow(val id: HeapId?, val cells: List<BoxCell>, val note: String?)

/**
 * What one chosen object shows. Two variables that hold the same object are one group with both names ([names]).
 * A 2D array has one row per inner array ([twoD]); then the first pointer is the row and the others are columns.
 */
internal data class BoxGroup(
    val names: List<String>,
    val twoD: Boolean,
    val rows: List<BoxRow>,
    /** For a 1D group: the markers under its boxes. For a 2D group: the markers under its columns. */
    val columnMarkers: List<BoxMarker>,
    /** 2D only: the marker of the first pointer, which names the row. */
    val rowMarkers: List<BoxMarker>,
    /** The box a written value came from (a copy `a[j] = a[i]`, or the second half of a swap): row and column. */
    val flyFrom: Pair<Int, Int>?,
    /** The box the step wrote that [flyFrom] feeds. */
    val flyTo: Pair<Int, Int>?,
)

internal data class BoxesState(val groups: List<BoxGroup>)

/** The value a name has for the boxes: the executing frame first, then the frames that called it, then the statics. */
internal fun lookup(step: Step, name: String): Value? {
    for (frame in step.frames.asReversed()) {
        for (scope in frame.scopes.asReversed()) {
            scope.variables.lastOrNull { it.name == name }?.let { return it.value }
        }
    }
    for (scope in step.statics) scope.variables.lastOrNull { it.name == name }?.let { return it.value }
    return null
}

/** Everything the boxes show at [stepIndex] for [spec]. A pure function of the trace. */
internal fun buildBoxes(trace: Trace, stepIndex: Int, spec: VizSpec.IndexedBoxes): BoxesState {
    val step = trace.steps[stepIndex]
    val previous = trace.steps.getOrNull(stepIndex - 1)
    val heap = step.heap
    val written = writtenBoxes(step)
    val wholeWritten = (step.event as? Event.Op)?.takeIf { it.name == "sort" || it.name == "fill" }?.target
    val reads = step.reads.filterIsInstance<Loc.Element>().map { it.obj to it.index }.toSet()

    // Group the variables by the object they hold, in the order the spec names them.
    val order = ArrayList<Any>()
    val namesOf = HashMap<Any, MutableList<String>>()
    for (name in spec.vars) {
        val value = lookup(step, name) ?: continue
        val key: Any = when (value) {
            is Value.Ref -> value.id
            Value.Null -> "null:$name"
            else -> continue
        }
        if (key !in namesOf) order.add(key)
        namesOf.getOrPut(key) { ArrayList() }.add(name)
    }

    val pointers = spec.pointers.mapNotNull { name -> pointerValue(step, name)?.let { name to it } }
    val uses = IndexUse.of(trace.source)
    val outside = outsideAccess(trace, stepIndex)
    val groups = order.map { key ->
        val names = namesOf.getValue(key)
        val id = key as? HeapId
        val obj = id?.let { heap[it] }
        if (id == null || obj == null) {
            BoxGroup(names, false, listOf(BoxRow(null, emptyList(), NULL_NOTE)), emptyList(), emptyList(), null, null)
        } else {
            groupOf(names, obj, heap, pointers, uses, outside, written, wholeWritten, reads, step, previous)
        }
    }
    return BoxesState(groups)
}

/**
 * A step that reaches outside an array, list or text. [uses] are the names its expression uses as indexes. [objects] are
 * the arrays it read outside of, or null when the step carries an index exception, which names no object.
 */
private class OutsideAccess(val uses: IndexUse.Uses, val objects: Set<HeapId>?)

/**
 * Whether step [stepIndex] really reads or writes outside (VISUALIZERS section 10): it throws an index exception, or it is
 * an `Unwind` or `finally` step that carries one, or it reads an element that is not there (TypeScript gives `undefined`).
 */
private fun outsideAccess(trace: Trace, stepIndex: Int): OutsideAccess? {
    var at = stepIndex
    while (at > 0 && (trace.steps[at].event is Event.Unwind || trace.steps[at].event == Event.Finally)) at--
    val thrown = trace.steps[at].event as? Event.Throw
    if (thrown != null && thrown.typeName.endsWith("IndexOutOfBoundsException")) {
        return OutsideAccess(IndexUse.scan(textOfSpan(trace.source, trace.steps[at].span)), null)
    }
    val step = trace.steps[stepIndex]
    val objects = step.reads.filterIsInstance<Loc.Element>().filter { read ->
        val array = step.heap[read.obj] as? ArrayObj
        array != null && (read.index < 0 || read.index >= array.elements.size)
    }.mapTo(HashSet()) { it.obj }
    return if (objects.isEmpty()) null else OutsideAccess(IndexUse.scan(textOfSpan(trace.source, step.span)), objects)
}

/** The source text [span] covers. */
private fun textOfSpan(source: String, span: Span): String {
    val lines = source.split('\n')
    return (span.startLine..span.endLine).joinToString("\n") { number ->
        val line = lines.getOrElse(number - 1) { "" }
        val from = if (number == span.startLine) (span.startCol - 1).coerceIn(0, line.length) else 0
        val to = if (number == span.endLine) (span.endCol - 1).coerceIn(from, line.length) else line.length
        line.substring(from, to)
    }
}

/** Shown in place of boxes for a variable that is `null`; the view turns it into text. */
internal const val NULL_NOTE = "null"

private fun pointerValue(step: Step, name: String): Int? {
    val value = lookup(step, name) as? Value.Prim ?: return null
    return value.text.toIntOrNull()
}

private fun writtenBoxes(step: Step): Set<Pair<HeapId, Int>> {
    val event = step.event
    val loc = (event as? Event.Assign)?.loc as? Loc.Element ?: return emptySet()
    return setOf(loc.obj to loc.index)
}

private fun groupOf(
    names: List<String>,
    obj: HeapObject,
    heap: Map<HeapId, HeapObject>,
    pointers: List<Pair<String, Int>>,
    uses: IndexUse.Uses,
    outside: OutsideAccess?,
    written: Set<Pair<HeapId, Int>>,
    wholeWritten: HeapId?,
    reads: Set<Pair<HeapId, Int>>,
    step: Step,
    previous: Step?,
): BoxGroup {
    fun cellsOf(o: HeapObject): List<BoxCell> = when (o) {
        is ArrayObj -> o.elements.mapIndexed { i, v ->
            BoxCell(cellText(v, heap), (o.id to i) in written || o.id == wholeWritten, (o.id to i) in reads)
        }
        is SeqObj -> o.elements.mapIndexed { i, v -> BoxCell(cellText(v, heap), false, (o.id to i) in reads) }
        is TextObj -> o.text.map { BoxCell(it.toString(), false, false) }
        // A builder is changed by a call, not by `Loc.Element`: the characters that are new at this step flash.
        is BuilderObj -> {
            val fresh = changedChars((previous?.heap?.get(o.id) as? BuilderObj)?.text, o.text)
            o.text.mapIndexed { i, c -> BoxCell(c.toString(), i in fresh, false) }
        }
        else -> emptyList()
    }

    /** [indexed] says whether the step's own expression uses the name as an index of this array. */
    fun markers(length: Int, list: List<Pair<String, Int>>, indexed: (IndexUse.Uses, String) -> Boolean): List<BoxMarker> =
        list.map { (name, value) ->
            val out = value < 0 || value >= length
            BoxMarker(name, value, if (out) length else value, out, out && outside != null && indexed(outside.uses, name))
        }

    /** False when the step read outside other arrays only. */
    fun reaches(ids: Collection<HeapId>): Boolean = outside?.objects?.let { read -> ids.any { it in read } } ?: true

    val top = BoxRow(obj.id, cellsOf(obj), null)
    val inner = (obj as? ArrayObj)?.elements?.map { (it as? Value.Ref)?.id?.let { id -> heap[id] } }
    val twoD = inner != null && inner.isNotEmpty() && obj.typeName.endsWith("[][]") && inner.all { it == null || it is ArrayObj }
    val aliases = namesHolding(step, obj.id) + names
    if (!twoD) {
        val length = top.cells.size
        val (from, to) = flight(step, previous, obj.id)
        val own = pointers.filter { (name, _) -> indexesOrNothing(uses, aliases, name) }
        val here = reaches(listOf(obj.id))
        val marks = markers(length, own) { step, name -> here && aliases.any { step.indexes(it, name) } }
        return BoxGroup(names, false, listOf(top), marks, emptyList(), from?.let { 0 to it }, to?.let { 0 to it })
    }
    val rows = inner!!.map { o -> if (o is ArrayObj) BoxRow(o.id, cellsOf(o), null) else BoxRow(null, emptyList(), NULL_NOTE) }
    val width = rows.maxOf { it.cells.size }
    // A variable of the program that holds one inner row (`int[] row = g[r]`) is indexed by the columns of that row.
    val innerAliases = inner.filterIsInstance<ArrayObj>().flatMapTo(HashSet()) { namesHolding(step, it.id) }
    val rowNames = pointers.filter { (name, _) -> aliases.any { name in uses.rows[it].orEmpty() } }
    val columnNames = pointers.filter { (name, _) ->
        aliases.any { name in uses.columns[it].orEmpty() } || innerAliases.any { name in uses.rows[it].orEmpty() }
    }
    // None of the pointers indexes this grid in the program: the lesson's order is all there is, first the row, then the columns.
    val fallback = rowNames.isEmpty() && columnNames.isEmpty()
    val loose = pointers.filter { (name, _) -> name !in uses.used }
    val here = reaches(rows.mapNotNull { it.id } + obj.id)
    val rowMarkers = markers(rows.size, if (fallback) loose.take(1) else rowNames) { step, name ->
        here && aliases.any { name in step.rows[it].orEmpty() }
    }
    val columnMarkers = markers(width, if (fallback) loose.drop(1) else columnNames) { step, name ->
        here && (aliases.any { name in step.columns[it].orEmpty() } || innerAliases.any { name in step.rows[it].orEmpty() })
    }
    val flights = inner.mapIndexedNotNull { r, o -> (o as? ArrayObj)?.let { r to flight(step, previous, it.id) } }
        .firstOrNull { it.second.second != null }
    return BoxGroup(
        names, true, rows, columnMarkers, rowMarkers,
        flights?.let { f -> f.second.first?.let { f.first to it } },
        flights?.let { f -> f.second.second?.let { f.first to it } },
    )
}

/** The names of the variables, in any frame of [step] and in the statics, that hold the object [id]. */
private fun namesHolding(step: Step, id: HeapId): Set<String> {
    val out = LinkedHashSet<String>()
    for (frame in step.frames) {
        for (scope in frame.scopes) {
            for (variable in scope.variables) if ((variable.value as? Value.Ref)?.id == id) out.add(variable.name)
        }
    }
    for (scope in step.statics) {
        for (variable in scope.variables) if ((variable.value as? Value.Ref)?.id == id) out.add(variable.name)
    }
    return out
}

/**
 * Whether the pointer [name] is drawn under an array that is held by the variables [aliases]: when the program indexes that
 * array with it. A name the program never uses as an index (`lo` beside `a[mid]`) is the lesson's own choice and stays.
 */
private fun indexesOrNothing(uses: IndexUse.Uses, aliases: Set<String>, name: String): Boolean =
    name !in uses.used || aliases.any { uses.indexes(it, name) }

/**
 * The characters of [now] that differ from [before]: what is left when the text both share at the start and at the end
 * is taken away. `abc` to `abcd` is box 3; `abc` to `Xabc` box 0; a reversed text every box from the first that changed to the last.
 * Empty when there is no earlier text or nothing changed.
 */
internal fun changedChars(before: String?, now: String): IntRange {
    if (before == null || before == now) return IntRange.EMPTY
    val limit = minOf(before.length, now.length)
    var prefix = 0
    while (prefix < limit && before[prefix] == now[prefix]) prefix++
    var suffix = 0
    while (suffix < limit - prefix && before[before.length - 1 - suffix] == now[now.length - 1 - suffix]) suffix++
    return prefix until now.length - suffix
}

private fun cellText(value: Value, heap: Map<HeapId, HeapObject>): String = when (value) {
    is Value.Prim -> if (value.typeName == "char") value.text else value.text
    Value.Null -> "null"
    Value.Unset -> "?"
    else -> value.show(heap)
}

/**
 * Where a value written by this step came from, in the array [id]: the element it was copied from (the step read
 * one: `a[j] = a[i]`), or, for the second half of a swap through a temporary, the element the step before wrote.
 * Gives the source index and the index written; both null when the step did not write this array.
 */
private fun flight(step: Step, previous: Step?, id: HeapId): Pair<Int?, Int?> {
    val event = step.event as? Event.Assign ?: return null to null
    val loc = event.loc as? Loc.Element ?: return null to null
    if (loc.obj != id) return null to null
    val read = step.reads.filterIsInstance<Loc.Element>().firstOrNull { it.obj == id && it.index != loc.index }
    if (read != null) return read.index to loc.index
    val before = previous?.event as? Event.Assign
    val beforeLoc = before?.loc as? Loc.Element
    // A swap: the step before wrote another box of this array, and the two boxes now hold each other's old values.
    if (before != null && beforeLoc != null && beforeLoc.obj == id && beforeLoc.index != loc.index && before.old == event.new && before.new == event.old) {
        return beforeLoc.index to loc.index
    }
    return null to loc.index
}

// ---- View ----

private val CELL_MIN_WIDTH = 40.dp
private val CELL_HEIGHT = 36.dp
private val CELL_GAP = 4.dp
private val CELL_PADDING = 10.dp
private val INDEX_HEIGHT = 18.dp
private val MARKER_HEIGHT = 22.dp
private val TITLE_HEIGHT = 24.dp
private val GROUP_GAP = 20.dp
private val GUTTER = 120.dp
private val EDGE = 12.dp
private val GLYPH_SIZE = 16.sp
private val SMALL_SIZE = 12.sp

/**
 * Arrays, strings and lists as rows of boxes with index numbers under them (VISUALIZERS section 10).
 * Pointer variables are markers under the box their value names; the box the step wrote flashes
 * and the boxes it read are outlined.
 */
@Composable
fun IndexedBoxesViz(
    trace: Trace,
    stepIndex: Int,
    spec: VizSpec.IndexedBoxes,
    modifier: Modifier = Modifier,
) {
    val state = remember(trace, stepIndex, spec) { buildBoxes(trace, stepIndex, spec) }
    if (state.groups.isEmpty()) {
        Box(modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.viz_boxes_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val pulse = rememberStepPulse(stepIndex)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val glyphs = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = GLYPH_SIZE)) }
    val small = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = SMALL_SIZE)) }
    val bold = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = SMALL_SIZE, fontWeight = FontWeight.Bold)) }

    val colors = MaterialTheme.colorScheme
    val code = LocalCodeColors.current
    val nullNote = stringResource(R.string.viz_boxes_null)
    val noElements = stringResource(R.string.viz_boxes_empty_array)
    val palette = BoxPalette(
        ink = colors.onSurface, faint = colors.onSurfaceVariant, border = colors.outline, fill = colors.surfaceVariant.copy(alpha = 0.4f),
        fresh = code.changedValue, onFresh = code.onChangedValue, flash = code.changedFlash,
        read = colors.primary, marker = colors.tertiary, error = colors.error,
    )
    val layout = remember(state, density) { layoutOf(state, density.density, glyphs) }

    val focus = layout.focus
    PanCanvas(
        contentWidth = layout.width,
        contentHeight = layout.height,
        focus = focus,
        focusKey = stepIndex,
        modifier = modifier,
    ) { _ ->
        val u = Units(density.density)
        for (box in layout.groups) {
            drawGroup(box, palette, glyphs, small, bold, u, pulse.value, nullNote, noElements)
        }
    }
}

private class BoxPalette(
    val ink: Color, val faint: Color, val border: Color, val fill: Color, val fresh: Color, val onFresh: Color, val flash: Color,
    val read: Color, val marker: Color, val error: Color,
)

private class Units(val d: Float) {
    val cellMin = CELL_MIN_WIDTH.value * d
    val cellH = CELL_HEIGHT.value * d
    val gap = CELL_GAP.value * d
    val pad = CELL_PADDING.value * d
    val indexH = INDEX_HEIGHT.value * d
    val markerH = MARKER_HEIGHT.value * d
    val titleH = TITLE_HEIGHT.value * d
    val groupGap = GROUP_GAP.value * d
    val gutter = GUTTER.value * d
    val edge = EDGE.value * d
}

/** Where one group sits on the canvas and how wide its boxes are. */
private class GroupLayout(val group: BoxGroup, val top: Float, val cellW: Float, val left: Float, val height: Float)

private class BoxesLayout(val groups: List<GroupLayout>, val width: Float, val height: Float, val focus: Rect?)

private fun layoutOf(state: BoxesState, density: Float, glyphs: GlyphCache): BoxesLayout {
    val u = Units(density)
    var y = u.edge
    var maxWidth = 0f
    val out = ArrayList<GroupLayout>()
    var focus: Rect? = null
    for (group in state.groups) {
        val widest = group.rows.flatMap { it.cells }.maxOfOrNull { glyphs[it.text].size.width } ?: 0
        val cellW = maxOf(u.cellMin, widest + 2 * u.pad)
        val left = u.edge + if (group.twoD) u.gutter else 0f
        val columns = group.rows.maxOf { it.cells.size }
        val pastEnd = if (group.columnMarkers.any { it.outOfRange }) 1 else 0
        val rowCount = group.rows.size + if (group.rowMarkers.any { it.outOfRange }) 1 else 0
        val height = if (group.twoD) {
            u.titleH + u.indexH + rowCount * (u.cellH + u.gap) + u.markerH
        } else {
            u.titleH + u.cellH + u.indexH + u.markerH + 4 * density
        }
        val width = left + (columns + pastEnd) * (cellW + u.gap) + u.edge
        maxWidth = maxOf(maxWidth, width)
        val g = GroupLayout(group, y, cellW, left, height)
        out.add(g)
        // The pan follows what the step is about: the written box, else the first marker.
        if (focus == null) focus = focusOf(g, u)
        y += height + u.groupGap
    }
    return BoxesLayout(out, maxWidth, y, focus)
}

private fun cellRect(g: GroupLayout, u: Units, row: Int, col: Int): Rect {
    val top = if (g.group.twoD) g.top + u.titleH + u.indexH + row * (u.cellH + u.gap) else g.top + u.titleH
    val left = g.left + col * (g.cellW + u.gap)
    return Rect(left, top, left + g.cellW, top + u.cellH)
}

private fun focusOf(g: GroupLayout, u: Units): Rect? {
    for ((r, row) in g.group.rows.withIndex()) {
        val c = row.cells.indexOfFirst { it.written }
        if (c >= 0) return cellRect(g, u, r, c).inflate(u.edge)
    }
    val marker = g.group.columnMarkers.firstOrNull() ?: return null
    return cellRect(g, u, 0, marker.at).inflate(u.edge)
}

private fun DrawScope.drawGroup(
    g: GroupLayout,
    p: BoxPalette,
    glyphs: GlyphCache,
    small: GlyphCache,
    bold: GlyphCache,
    u: Units,
    pulse: Float,
    nullNote: String,
    noElements: String,
) {
    val group = g.group
    val thin = 1.dp.toPx()
    val thick = 2.dp.toPx()
    // The title: the names of the variables that hold this array.
    val title = group.names.joinToString(", ")
    text(bold[title], p.ink, u.edge, g.top + (u.titleH - bold[title].size.height) / 2f)
    for ((r, row) in group.rows.withIndex()) {
        if (row.note != null) {
            val note = small[nullNote]
            text(note, p.faint, g.left, cellRect(g, u, r, 0).top + (u.cellH - note.size.height) / 2f)
            continue
        }
        if (row.cells.isEmpty()) {
            val note = small[noElements]
            text(note, p.faint, g.left, cellRect(g, u, r, 0).top + (u.cellH - note.size.height) / 2f)
        }
        for ((c, cell) in row.cells.withIndex()) {
            val rect = cellRect(g, u, r, c)
            drawRect(p.fill, rect.topLeft, rect.size)
            if (cell.written) {
                drawRect(p.fresh, rect.topLeft, rect.size)
                drawRect(p.flash.copy(alpha = pulse * 0.8f), rect.topLeft, rect.size)
            }
            drawRect(p.border, rect.topLeft, rect.size, style = Stroke(thin))
            if (cell.read) drawRect(p.read, rect.topLeft, rect.size, style = Stroke(thick))
            val glyph = glyphs[cell.text]
            val flying = group.flyTo == r to c && group.flyFrom != null && pulse > 0f
            if (!flying) {
                text(glyph, if (cell.written) p.onFresh else p.ink, rect.left + (rect.width - glyph.size.width) / 2f, rect.top + (rect.height - glyph.size.height) / 2f)
            }
            // The index number under the box (for 2D: the column numbers are drawn once, above the grid).
            if (!group.twoD) {
                val number = small[c.toString()]
                text(number, p.faint, rect.left + (rect.width - number.size.width) / 2f, rect.bottom + (u.indexH - number.size.height) / 2f)
            } else if (r == 0) {
                val number = small[c.toString()]
                text(number, p.faint, rect.left + (rect.width - number.size.width) / 2f, g.top + u.titleH + (u.indexH - number.size.height) / 2f)
            }
        }
        if (group.twoD) {
            val number = small["[$r]"]
            val rect = cellRect(g, u, r, 0)
            text(number, p.faint, u.edge, rect.top + (rect.height - number.size.height) / 2f)
        }
    }
    // A value flying from the box it was copied from to the box it was written to.
    val from = group.flyFrom
    val to = group.flyTo
    if (from != null && to != null && pulse > 0f) {
        val text = group.rows.getOrNull(to.first)?.cells?.getOrNull(to.second)?.text
        if (text != null) {
            val a = cellRect(g, u, from.first, from.second)
            val b = cellRect(g, u, to.first, to.second)
            val glyph = glyphs[text]
            val x = b.left + (a.left - b.left) * pulse
            val y = b.top + (a.top - b.top) * pulse - 6.dp.toPx() * kotlin.math.sin(Math.PI * (1f - pulse)).toFloat()
            text(glyph, p.onFresh, x + (b.width - glyph.size.width) / 2f, y + (b.height - glyph.size.height) / 2f)
        }
    }
    // The box past the end, where a marker outside the array sits.
    if (group.columnMarkers.any { it.outOfRange }) {
        val columns = group.rows.maxOf { it.cells.size }
        val rect = cellRect(g, u, 0, columns)
        val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        val h = if (group.twoD) (group.rows.size * (u.cellH + u.gap) - u.gap) else u.cellH
        val color = if (group.columnMarkers.any { it.error }) p.error else p.faint
        drawRect(color, rect.topLeft, Size(rect.width, h), style = Stroke(thick, pathEffect = dash))
    }
    drawMarkers(g, p, small, bold, u)
}

private fun DrawScope.drawMarkers(g: GroupLayout, p: BoxPalette, small: GlyphCache, bold: GlyphCache, u: Units) {
    val group = g.group
    val rows = group.rows.size
    // Markers that sit under the same box share one label.
    val byBox = group.columnMarkers.groupBy { it.at to it.outOfRange }
    val baseTop = if (group.twoD) g.top + u.titleH + u.indexH + (rows + if (group.rowMarkers.any { it.outOfRange }) 1 else 0) * (u.cellH + u.gap)
    else g.top + u.titleH + u.cellH + u.indexH
    for ((key, list) in byBox) {
        val (at, out) = key
        val label = list.joinToString(", ") { if (out) "${it.name} = ${it.value}" else it.name }
        val glyph = bold[label]
        val centre = g.left + at * (g.cellW + u.gap) + g.cellW / 2f
        val color = if (list.any { it.error }) p.error else if (out) p.faint else p.marker
        // A small arrow pointing up at the box.
        val tip = baseTop + 2.dp.toPx()
        drawLine(color, Offset(centre, tip), Offset(centre - 4.dp.toPx(), tip + 5.dp.toPx()), 1.5.dp.toPx())
        drawLine(color, Offset(centre, tip), Offset(centre + 4.dp.toPx(), tip + 5.dp.toPx()), 1.5.dp.toPx())
        // Centred under the box, but a long label (`lo, mid, hi`) under the first box stays on the canvas.
        text(glyph, color, (centre - glyph.size.width / 2f).coerceAtLeast(2.dp.toPx()), tip + 6.dp.toPx())
    }
    if (group.twoD) {
        for (marker in group.rowMarkers) {
            val label = (if (marker.outOfRange) "${marker.name} = ${marker.value}" else marker.name) + " ▶"
            val glyph = bold[label]
            val top = cellRect(g, u, 0, 0).top + marker.at * (u.cellH + u.gap)
            val color = if (marker.error) p.error else if (marker.outOfRange) p.faint else p.marker
            text(glyph, color, g.left - 6.dp.toPx() - glyph.size.width, top + (u.cellH - glyph.size.height) / 2f)
            if (marker.outOfRange) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                val width = group.rows.maxOf { it.cells.size } * (g.cellW + u.gap) - u.gap
                drawRect(color, Offset(g.left, top), Size(width, u.cellH), style = Stroke(2.dp.toPx(), pathEffect = dash))
            }
        }
    }
}

private fun DrawScope.text(layout: TextLayoutResult, color: Color, x: Float, y: Float) {
    drawText(layout, color, Offset(x, y))
}
