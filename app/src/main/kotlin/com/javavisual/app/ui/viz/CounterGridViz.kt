package com.javavisual.app.ui.viz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.LoopPart
import com.javavisual.trace.LoopPos
import com.javavisual.trace.Step
import com.javavisual.trace.Trace
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** A cell of a grid; both numbers start at 1. */
internal data class GridCell(val row: Int, val col: Int)

/** What one counter chip shows: the counter, and the latest check of its loop. */
internal data class LoopChip(
    /** The counter's name, or null when the loop has no counter the index could find. */
    val name: String?,
    /** Its value now, or null when it does not exist at this step. */
    val value: String?,
    /** The loop's condition as written (`j <= i`), or null before its first check. */
    val condition: String?,
    /** The same with the values filled in (`3 <= 2`). */
    val evaluated: String?,
    val result: Boolean?,
    /** The current step wrote the counter. */
    val justChanged: Boolean,
)

/** Everything the grid shows at one step. */
internal data class CounterGridState(
    /** Outer rounds started so far. */
    val rows: Int,
    /** The furthest inner round any row has reached so far. */
    val cols: Int,
    val rowLabels: List<String>,
    val colLabels: List<String>,
    /** The visited cells, each with its number in visiting order. */
    val visited: Map<GridCell, Int>,
    /** The cell whose inner body is running at this step. */
    val current: GridCell?,
    val bodyRuns: Int,
    val outer: LoopChip,
    val inner: LoopChip,
)

/** One run of the outer loop. A grid shows one run; when the outer loop starts again the grid starts again. */
internal class GridRun(
    /** The first step of each outer round. */
    val rowStarts: IntArray,
    /** The first step of each run of the inner body, in visiting order, and the cell it filled. */
    val visitSteps: IntArray,
    val visitRows: IntArray,
    val visitCols: IntArray,
    /** For each inner round number: the steps at which a round with that number started. */
    val colStarts: List<IntArray>,
) {
    /** The furthest inner round among the first n visits, for every n. */
    val maxCols: IntArray = IntArray(visitCols.size).also { out ->
        var max = 0
        for (i in visitCols.indices) {
            max = maxOf(max, visitCols[i])
            out[i] = max
        }
    }
}

/**
 * The cells of one pair of nested loops (VISUALIZERS section 5). Built once per trace;
 * [stateAt] then answers with a few binary searches.
 */
internal class CounterGridIndex(
    private val outerLine: Int,
    private val innerLine: Int,
    val outerVar: String?,
    val innerVar: String?,
    private val runs: List<GridRun>,
    /** The first step of each run of the outer loop. */
    private val runStarts: IntArray,
    /** The steps that hold each loop's own checks. */
    private val outerChecks: IntArray,
    private val innerChecks: IntArray,
) {
    fun stateAt(trace: Trace, stepIndex: Int): CounterGridState {
        val step = trace.steps[stepIndex]
        val written = writtenName(step.event)
        val outerChip = chip(trace, step, stepIndex, outerVar, outerChecks, written)
        val innerChip = chip(trace, step, stepIndex, innerVar, innerChecks, written)
        val runAt = lastAtOrBefore(runStarts, stepIndex)
        if (runAt < 0) return CounterGridState(0, 0, emptyList(), emptyList(), emptyMap(), null, 0, outerChip, innerChip)
        val run = runs[runAt]

        val rows = lastAtOrBefore(run.rowStarts, stepIndex) + 1
        val visits = lastAtOrBefore(run.visitSteps, stepIndex) + 1
        val cols = if (visits == 0) 0 else run.maxCols[visits - 1]
        val visited = HashMap<GridCell, Int>(visits * 2)
        for (i in 0 until visits) visited[GridCell(run.visitRows[i], run.visitCols[i])] = i + 1

        val rowLabels = List(rows) { r -> label(trace, run.rowStarts[r], outerVar, r + 1) }
        val colLabels = List(cols) { c ->
            val starts = run.colStarts[c]
            val at = lastAtOrBefore(starts, stepIndex)
            if (at < 0) (c + 1).toString() else label(trace, starts[at], innerVar, c + 1)
        }
        return CounterGridState(rows, cols, rowLabels, colLabels, visited, currentCell(step), visits, outerChip, innerChip)
    }

    /**
     * A header: the counter with its value at the first step of the round (`i = 2`), so it cannot
     * be read as something the program printed. Without a counter it is the round number.
     */
    private fun label(trace: Trace, stepIndex: Int, counter: String?, round: Int): String {
        val step = trace.steps[stepIndex]
        val value = counter?.let { valueOf(step, it)?.show(step.heap) } ?: return round.toString()
        return "$counter = $value"
    }

    private fun chip(trace: Trace, step: Step, stepIndex: Int, counter: String?, checks: IntArray, written: String?): LoopChip {
        val at = lastAtOrBefore(checks, stepIndex)
        val check = if (at < 0) null else trace.steps[checks[at]].event as? Event.Condition
        return LoopChip(
            name = counter,
            value = counter?.let { valueOf(step, it)?.show(step.heap) },
            condition = check?.text,
            evaluated = check?.evaluated,
            result = check?.result,
            justChanged = counter != null && counter == written,
        )
    }

    private fun currentCell(step: Step): GridCell? {
        val (outer, inner) = loopPair(step, outerLine, innerLine) ?: return null
        return if (inner != null && inner.part == LoopPart.BODY) GridCell(outer.iteration, inner.iteration) else null
    }
}

/** Where the executing frame is in the two loops; the inner one is null while only the outer runs. */
private fun loopPair(step: Step, outerLine: Int, innerLine: Int): Pair<LoopPos, LoopPos?>? {
    val loops = step.frames.lastOrNull()?.loops ?: return null
    val at = loops.indexOfLast { it.loopLine == outerLine }
    if (at < 0) return null
    var inner: LoopPos? = null
    for (i in at + 1 until loops.size) {
        if (loops[i].loopLine == innerLine) inner = loops[i]
    }
    return loops[at] to inner
}

/** True for the steps that make a round real: its body, and the check that let it start. */
private fun runsRound(pos: LoopPos, event: Event): Boolean = when (pos.part) {
    LoopPart.BODY -> true
    LoopPart.CONDITION -> (event as? Event.Condition)?.result == true
    else -> false
}

/**
 * A step whose executing frame is inside both loops with the inner one in its body visits the
 * cell `(outer round, inner round)`. The counter of a loop is `spec.outerVar` / `spec.innerVar`,
 * or else the first variable declared or assigned in the loop's init part.
 */
internal fun buildCounterGrid(trace: Trace, spec: VizSpec.CounterGrid): CounterGridIndex {
    class Building(val start: Int) {
        val rowStarts = ArrayList<Int>()
        val visitSteps = ArrayList<Int>()
        val visitRows = ArrayList<Int>()
        val visitCols = ArrayList<Int>()
        val colStarts = ArrayList<ArrayList<Int>>()

        /** `(inner run, inner round)` of the latest round start and of the latest visit. */
        var lastRound = -1L
        var lastVisit = -1L
    }

    val runs = LinkedHashMap<Int, Building>()
    val outerChecks = ArrayList<Int>()
    val innerChecks = ArrayList<Int>()
    var outerVar = spec.outerVar
    var innerVar = spec.innerVar

    for ((i, step) in trace.steps.withIndex()) {
        val (outer, inner) = loopPair(step, spec.outerLine, spec.innerLine) ?: continue
        val run = runs.getOrPut(outer.run) { Building(i) }
        val event = step.event

        if (inner == null) {
            if (outer.part == LoopPart.INIT && outerVar == null) outerVar = writtenName(event)
            if (outer.part == LoopPart.CONDITION && event is Event.Condition) outerChecks.add(i)
        }
        if (outer.iteration == run.rowStarts.size + 1 && runsRound(outer, event)) run.rowStarts.add(i)
        if (inner == null) continue

        if (inner.part == LoopPart.INIT && innerVar == null) innerVar = writtenName(event)
        if (inner.part == LoopPart.CONDITION && event is Event.Condition) innerChecks.add(i)
        val key = inner.run.toLong() shl 32 or inner.iteration.toLong()
        if (inner.iteration >= 1 && runsRound(inner, event) && key != run.lastRound) {
            run.lastRound = key
            while (run.colStarts.size < inner.iteration) run.colStarts.add(ArrayList())
            run.colStarts[inner.iteration - 1].add(i)
        }
        if (inner.part == LoopPart.BODY && inner.iteration >= 1 && outer.iteration >= 1 && key != run.lastVisit) {
            run.lastVisit = key
            run.visitSteps.add(i)
            run.visitRows.add(outer.iteration)
            run.visitCols.add(inner.iteration)
        }
    }

    return CounterGridIndex(
        outerLine = spec.outerLine,
        innerLine = spec.innerLine,
        outerVar = outerVar,
        innerVar = innerVar,
        runs = runs.values.map { b ->
            GridRun(b.rowStarts.toIntArray(), b.visitSteps.toIntArray(), b.visitRows.toIntArray(), b.visitCols.toIntArray(), b.colStarts.map { it.toIntArray() })
        },
        runStarts = runs.values.map { it.start }.toIntArray(),
        outerChecks = outerChecks.toIntArray(),
        innerChecks = innerChecks.toIntArray(),
    )
}

// ---- View ----

private val CELL = 40.dp
private val HEADER_FONT = 11.sp
private val CELL_PADDING = 4.dp

/** What a visited cell shows: its place in visiting order, marked so it is not read as output. */
internal fun runLabel(number: Int): String = "#$number"

/**
 * Two counters and the grid of inner-body runs they produce (VISUALIZERS section 5): rows are
 * outer rounds, columns are inner rounds. With `j <= n` the filled cells make a rectangle,
 * with `j <= i` a triangle.
 */
@Composable
fun CounterGridViz(trace: Trace, stepIndex: Int, spec: VizSpec.CounterGrid, modifier: Modifier = Modifier) {
    val index = remember(trace, spec) { buildCounterGrid(trace, spec) }
    val state = remember(index, stepIndex) { index.stateAt(trace, stepIndex) }
    val pulse = rememberStepPulse(stepIndex)
    val colors = MaterialTheme.colorScheme

    Column(modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(state.outer, spec.outerLine, pulse, Modifier.weight(1f))
            Chip(state.inner, spec.innerLine, pulse, Modifier.weight(1f))
        }
        Text(
            stringResource(R.string.viz_grid_body_runs, state.bodyRuns),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Text(
            stringResource(
                R.string.viz_grid_map,
                index.outerVar ?: stringResource(R.string.viz_grid_outer_round),
                index.innerVar ?: stringResource(R.string.viz_grid_inner_round),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )

        val cell = with(LocalDensity.current) { CELL.toPx() }
        val padding = with(LocalDensity.current) { CELL_PADDING.toPx() }
        val measurer = rememberTextMeasurer()
        val labelStyle = remember { CodeTextStyle.copy(fontWeight = FontWeight.Bold, fontSize = HEADER_FONT) }
        val glyphs = remember(measurer) { GlyphCache(measurer, CodeTextStyle) }
        val labels = remember(measurer) { GlyphCache(measurer, labelStyle) }
        // The font has one width for every character, so the longest text is the widest.
        val glyphWidth = remember(measurer) { measurer.measure("0", CodeTextStyle).size.width.toFloat() }
        val labelWidth = remember(measurer) { measurer.measure("0", labelStyle).size.width.toFloat() }
        // A box is CELL wide, and wider only when a header or a number would not fit in it.
        val headWidth = maxOf(cell, (state.rowLabels.maxOfOrNull { it.length } ?: 0) * labelWidth + padding)
        val colWidth = maxOf(
            cell,
            (state.colLabels.maxOfOrNull { it.length } ?: 0) * labelWidth + padding,
            runLabel(state.bodyRuns).length * glyphWidth + padding,
        )
        val filled = colors.primaryContainer
        val onFilled = colors.onPrimaryContainer
        val now = LocalCodeColors.current.changedValue
        val onNow = LocalCodeColors.current.onChangedValue
        val nowFlash = LocalCodeColors.current.changedFlash
        val line = colors.outlineVariant
        val headerInk = colors.onSurfaceVariant
        val focus = state.current?.let {
            val left = headWidth + (it.col - 1) * colWidth
            Rect(left, it.row * cell, left + colWidth, (it.row + 1) * cell)
        }

        // Row 0 and column 0 of the drawing hold the headers.
        PanCanvas(
            contentWidth = headWidth + state.cols * colWidth,
            contentHeight = (state.rows + 1) * cell,
            focus = focus,
            focusKey = stepIndex,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { visible ->
            val firstRow = (visible.top / cell).toInt().coerceAtLeast(0)
            val lastRow = (visible.bottom / cell).toInt().coerceAtMost(state.rows)
            val firstCol = if (visible.left < headWidth) 0 else ((visible.left - headWidth) / colWidth).toInt() + 1
            val lastCol = if (visible.right < headWidth) 0 else (((visible.right - headWidth) / colWidth).toInt() + 1).coerceAtMost(state.cols)
            for (r in firstRow..lastRow) {
                for (c in firstCol..lastCol) {
                    val left = if (c == 0) 0f else headWidth + (c - 1) * colWidth
                    val width = if (c == 0) headWidth else colWidth
                    val top = r * cell
                    when {
                        r == 0 && c == 0 -> {}
                        r == 0 -> centered(labels[state.colLabels[c - 1]], headerInk, left, top, width, cell)
                        c == 0 -> centered(labels[state.rowLabels[r - 1]], headerInk, left, top, width, cell)
                        else -> {
                            val here = GridCell(r, c)
                            val number = state.visited[here]
                            val isNow = here == state.current
                            val inset = cell * CELL_GAP
                            val box = Size(width - 2 * inset, cell - 2 * inset)
                            val corner = CornerRadius(cell * CELL_CORNER)
                            if (number == null) {
                                drawRoundRect(line, Offset(left + inset, top + inset), box, corner, style = Stroke(width = 1.dp.toPx()))
                            } else {
                                val fill = if (isNow) lerp(now, nowFlash, pulse.value * FLASH_STRENGTH) else filled
                                drawRoundRect(fill, Offset(left + inset, top + inset), box, corner)
                                centered(glyphs[runLabel(number)], if (isNow) onNow else onFilled, left, top, width, cell)
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val CELL_GAP = 0.06f
private const val CELL_CORNER = 0.12f
private const val FLASH_STRENGTH = 0.35f

private fun DrawScope.centered(text: TextLayoutResult, color: Color, left: Float, top: Float, width: Float, height: Float) {
    drawText(text, color, Offset(left + (width - text.size.width) / 2f, top + (height - text.size.height) / 2f))
}

/** `i = 2`, and under it the loop's condition as written and with the values filled in. */
@Composable
private fun Chip(chip: LoopChip, loopLine: Int, pulse: State<Float>, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val rest = if (chip.justChanged) LocalCodeColors.current.changedValue else colors.surfaceVariant
    val flash = LocalCodeColors.current.changedFlash
    val ink = if (chip.justChanged) LocalCodeColors.current.onChangedValue else colors.onSurfaceVariant
    val radius = with(LocalDensity.current) { 8.dp.toPx() }
    Column(
        modifier
            .drawBehind {
                val strength = if (chip.justChanged) pulse.value * FLASH_STRENGTH else 0f
                drawRoundRect(lerp(rest, flash, strength), cornerRadius = CornerRadius(radius))
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        val title = when {
            chip.name == null -> stringResource(R.string.viz_grid_loop_on_line, loopLine)
            chip.value == null -> chip.name
            else -> stringResource(R.string.viz_grid_counter, chip.name, chip.value)
        }
        Text(title, style = CodeTextStyle, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(chip.condition ?: "", style = CodeTextStyle, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val filledIn = if (chip.evaluated == null || chip.result == null) "" else stringResource(R.string.viz_grid_check, chip.evaluated, chip.result.toString())
        Text(filledIn, style = CodeTextStyle, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
