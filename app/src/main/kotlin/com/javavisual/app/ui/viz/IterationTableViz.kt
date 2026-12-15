package com.javavisual.app.ui.viz

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Event
import com.javavisual.trace.LoopPart
import com.javavisual.trace.Trace
import com.javavisual.trace.show
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** One row: one round of the loop. [steps] are the steps the row covers, in order. */
internal class IterationRow(val run: Int, val round: Int, val steps: IntArray)

/**
 * Every row a trace gives for one loop, and for each step how many rows exist and which one
 * the step belongs to. Built once per trace; every question after that is a lookup.
 */
internal class IterationTableIndex(
    val columns: List<String>,
    val rows: List<IterationRow>,
    private val rowOfStep: IntArray,
    private val rowsUpTo: IntArray,
) {
    /** How many rows have started at [stepIndex]. Rows that have not happened yet are not shown. */
    fun rowCount(stepIndex: Int): Int = rowsUpTo[stepIndex]

    /** The row [stepIndex] is part of, or -1: an update step and the last check belong to no row. */
    fun currentRow(stepIndex: Int): Int = rowOfStep[stepIndex]

    /** True when [row] is the first of another run of the loop: a divider goes above it. */
    fun startsRun(row: Int): Boolean = row > 0 && rows[row].run != rows[row - 1].run

    /** The cells of [row] as they are at [stepIndex]: each column's value at the row's last step so far. */
    fun cells(trace: Trace, row: Int, stepIndex: Int): List<String> {
        val covered = rows[row].steps
        val at = lastAtOrBefore(covered, stepIndex)
        if (at < 0) return columns.map { "" }
        val step = trace.steps[covered[at]]
        return columns.map { name -> valueOf(step, name)?.show(step.heap) ?: "" }
    }
}

/**
 * A row is one `(run, round)` of the loop on `spec.loopLine`. It covers the steps of that round
 * whose loop part is BODY, the check that started the round, and the declaration of a for-each's
 * variable that follows it. Update steps and a check that is false belong to no row, so `i++` in a
 * `for` header does not disturb the finished row.
 */
internal fun buildIterationTable(trace: Trace, spec: VizSpec.IterationTable): IterationTableIndex {
    class Building(val run: Int, val round: Int) {
        val steps = ArrayList<Int>()
    }

    val rows = ArrayList<Building>()
    val byKey = HashMap<Long, Int>()
    val rowOfStep = IntArray(trace.steps.size) { -1 }
    val rowsUpTo = IntArray(trace.steps.size)
    for ((i, step) in trace.steps.withIndex()) {
        val pos = step.frames.lastOrNull()?.loops?.lastOrNull { it.loopLine == spec.loopLine }
        val covered = pos != null && when (pos.part) {
            LoopPart.BODY -> true
            // The check that starts a round, and the step that gives a for-each its variable (`int x = ...` on the loop line):
            // it comes after the check, so without it the variable's cell stays blank until the body runs.
            LoopPart.CONDITION -> (step.event as? Event.Condition)?.result == true || step.event is Event.Declare
            else -> false
        }
        if (pos != null && covered) {
            val key = pos.run.toLong() shl 32 or pos.iteration.toLong()
            val row = byKey.getOrPut(key) {
                rows.add(Building(pos.run, pos.iteration))
                rows.lastIndex
            }
            rows[row].steps.add(i)
            rowOfStep[i] = row
        }
        rowsUpTo[i] = rows.size
    }
    return IterationTableIndex(spec.columns, rows.map { IterationRow(it.run, it.round, it.steps.toIntArray()) }, rowOfStep, rowsUpTo)
}

// ---- View ----

private val ROUND_WIDTH = 64.dp
private val CELL_WIDTH = 84.dp
private val ROW_HEIGHT = 32.dp

/**
 * A table that grows by one row per round of a loop (VISUALIZERS section 4). The current round's
 * row is highlighted and its cells follow the body as it runs. Stepping back removes rows.
 */
@Composable
fun IterationTableViz(trace: Trace, stepIndex: Int, spec: VizSpec.IterationTable, modifier: Modifier = Modifier) {
    val index = remember(trace, spec) { buildIterationTable(trace, spec) }
    val count = index.rowCount(stepIndex)
    val current = index.currentRow(stepIndex)
    val changed = if (current >= 0) writtenName(trace.steps[stepIndex].event) else null
    val pulse = rememberStepPulse(stepIndex)
    val colors = MaterialTheme.colorScheme

    val list = rememberLazyListState()
    // Keep the row being worked on in view; when no round is running, the newest row.
    val target = if (current >= 0) current else count - 1
    LaunchedEffect(target, count) {
        val visible = list.layoutInfo.visibleItemsInfo
        if (target < 0 || visible.isEmpty()) return@LaunchedEffect
        val first = visible.first().index
        val end = list.layoutInfo.viewportEndOffset
        val lastWhole = visible.lastOrNull { it.offset + it.size <= end }?.index ?: first
        if (target < first) {
            list.scrollToItem(target)
        } else if (target > lastWhole) {
            list.scrollToItem((target - (lastWhole - first)).coerceAtLeast(0))
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .horizontalScroll(rememberScrollState())
            .padding(8.dp),
    ) {
        Column(
            Modifier
                .width(ROUND_WIDTH + CELL_WIDTH * index.columns.size)
                .fillMaxHeight(),
        ) {
            Row(Modifier.height(ROW_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
                HeaderCell(stringResource(R.string.viz_table_round), Modifier.width(ROUND_WIDTH))
                for (name in index.columns) HeaderCell(name, Modifier.width(CELL_WIDTH))
            }
            HorizontalDivider(color = colors.outline)
            if (count == 0) {
                Text(
                    stringResource(R.string.viz_table_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            LazyColumn(state = list, modifier = Modifier.weight(1f)) {
                items(count) { row ->
                    val isCurrent = row == current
                    Column {
                        // A thin line between two runs of the same loop.
                        if (index.startsRun(row)) HorizontalDivider(color = colors.outline)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(ROW_HEIGHT)
                                .background(if (isCurrent) colors.primaryContainer else Color.Transparent),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val ink = if (isCurrent) colors.onPrimaryContainer else colors.onSurface
                            ValueCell(index.rows[row].round.toString(), ink, Modifier.width(ROUND_WIDTH))
                            val cells = index.cells(trace, row, stepIndex)
                            for ((column, text) in cells.withIndex()) {
                                if (isCurrent && index.columns[column] == changed) {
                                    ChangedCell(text, pulse, Modifier.width(CELL_WIDTH))
                                } else {
                                    ValueCell(text, ink, Modifier.width(CELL_WIDTH))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text,
        style = CodeTextStyle,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = 6.dp),
    )
}

@Composable
private fun ValueCell(text: String, color: Color, modifier: Modifier) {
    Text(text, style = CodeTextStyle, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier.padding(horizontal = 6.dp))
}

/** The cell the current step wrote: the "changed" color, flashing brighter right after the step. */
@Composable
private fun ChangedCell(text: String, pulse: State<Float>, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val rest = LocalCodeColors.current.changedValue
    val flash = LocalCodeColors.current.changedFlash
    Text(
        text,
        style = CodeTextStyle,
        fontWeight = FontWeight.Bold,
        color = LocalCodeColors.current.onChangedValue,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .drawBehind { drawRect(lerp(rest, flash, pulse.value * FLASH_STRENGTH)) }
            .padding(horizontal = 6.dp),
    )
}

/** How far the flash goes toward the strong color; the text must stay readable all the way. */
private const val FLASH_STRENGTH = 0.35f
