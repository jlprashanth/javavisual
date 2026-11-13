package com.javavisual.app.ui.viz

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec

// ---- Index ----

/** A cell of the character grid; both numbers start at 0. */
internal data class CharCell(val row: Int, val col: Int)

/**
 * Where each line of a text starts, so that "which cell is character number k in" is a lookup.
 * A line ends at `\n`. The line end itself sits in the cell after the line's last character.
 */
internal class CharGridIndex(val text: String) {
    private val lineStarts: IntArray

    /** For each row: the longest line among the rows up to and including it, in characters. */
    private val widest: IntArray

    init {
        val starts = ArrayList<Int>()
        starts.add(0)
        for (i in text.indices) if (text[i] == '\n') starts.add(i + 1)
        lineStarts = starts.toIntArray()
        widest = IntArray(lineStarts.size)
        var max = 0
        for (row in lineStarts.indices) {
            max = maxOf(max, lineEnd(row) - lineStarts[row])
            widest[row] = max
        }
    }

    /** The cell of the character at [offset]; for `offset == text.length`, the cell the next character will go in. */
    fun cellOf(offset: Int): CharCell {
        val row = lastAtOrBefore(lineStarts, offset).coerceAtLeast(0)
        return CharCell(row, offset - lineStarts[row])
    }

    fun lineStart(row: Int): Int = lineStarts[row]

    /** The offset of the `\n` that ends [row], or the length of the text for a last line without one. */
    fun lineEnd(row: Int): Int = if (row + 1 < lineStarts.size) lineStarts[row + 1] - 1 else text.length

    /** Rows in use when the first [length] characters are shown: the cursor's row is the last. */
    fun rowsAt(length: Int): Int = cellOf(length).row + 1

    /** Columns in use when the first [length] characters are shown, counting line-end cells and the cursor's cell. */
    fun colsAt(length: Int): Int {
        val cursor = cellOf(length)
        val finished = if (cursor.row > 0) widest[cursor.row - 1] + 1 else 0
        return maxOf(cursor.col + 1, finished)
    }
}

internal fun buildCharGrid(text: String): CharGridIndex = CharGridIndex(text)

/** How much of the output a step shows, and from where on it is what that step itself printed. */
internal data class CharGridState(val shown: Int, val freshFrom: Int)

/** The output so far is `stdout` up to the step's `outLen`; the fresh part starts at the previous step's. */
internal fun charGridAt(trace: Trace, stepIndex: Int): CharGridState {
    val shown = trace.steps[stepIndex].outLen.coerceIn(0, trace.stdout.length)
    val before = if (stepIndex == 0) shown else trace.steps[stepIndex - 1].outLen.coerceIn(0, shown)
    return CharGridState(shown, before)
}

/** The offset of the first character that differs, or null when the two texts are the same. */
internal fun firstDifference(expected: String, actual: String): Int? {
    val common = minOf(expected.length, actual.length)
    for (i in 0 until common) if (expected[i] != actual[i]) return i
    return if (expected.length == actual.length) null else common
}

// ---- Views ----

private val CELL_WIDTH = 20.dp
private val CELL_HEIGHT = 28.dp
private val GRID_PADDING = 8.dp
private val GLYPH_SIZE = 16.sp

private const val DOT = "·"
private const val LINE_END = "↵"
private const val TAB = "→"

/**
 * The output so far, one character per cell (VISUALIZERS section 6). What the current step printed
 * is highlighted, and an outlined cell shows where the next character will go. The dots switch
 * shows spaces as middle dots and marks every line end.
 */
@Composable
fun CharGridViz(
    trace: Trace,
    stepIndex: Int,
    @Suppress("UNUSED_PARAMETER") spec: VizSpec.CharGrid,
    modifier: Modifier = Modifier,
    dotsDefault: Boolean = false,
) {
    val index = remember(trace) { buildCharGrid(trace.stdout) }
    val (shown, freshFrom) = charGridAt(trace, stepIndex)
    var dots by rememberSaveable { mutableStateOf(dotsDefault) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (shown == 0) stringResource(R.string.player_no_output) else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            DotsSwitch(dots, onChange = { dots = it })
        }
        CharGrid(index, shown, freshFrom, cursor = true, dots = dots, mark = null, focusKey = stepIndex, modifier = Modifier.fillMaxWidth().weight(1f))
    }
}

/**
 * Compare mode: the expected and the actual output stacked, with the first cell that differs
 * outlined in the error color in both.
 */
@Composable
fun CharGridCompare(expected: String, actual: String, modifier: Modifier = Modifier, dotsDefault: Boolean = false) {
    val expectedIndex = remember(expected) { buildCharGrid(expected) }
    val actualIndex = remember(actual) { buildCharGrid(actual) }
    val difference = remember(expected, actual) { firstDifference(expected, actual) }
    var dots by rememberSaveable { mutableStateOf(dotsDefault) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GridTitle(stringResource(R.string.viz_chars_expected), Modifier.weight(1f))
            DotsSwitch(dots, onChange = { dots = it })
        }
        CharGrid(expectedIndex, expected.length, expected.length, cursor = false, dots = dots, mark = difference, focusKey = difference, modifier = Modifier.fillMaxWidth().weight(1f))
        GridTitle(stringResource(R.string.viz_chars_actual), Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        CharGrid(actualIndex, actual.length, actual.length, cursor = false, dots = dots, mark = difference, focusKey = difference, modifier = Modifier.fillMaxWidth().weight(1f))
    }
}

@Composable
private fun GridTitle(text: String, modifier: Modifier) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/** The switch labelled with a middle dot. */
@Composable
private fun DotsSwitch(dots: Boolean, onChange: (Boolean) -> Unit) {
    val description = stringResource(R.string.viz_chars_dots)
    FilterChip(
        selected = dots,
        onClick = { onChange(!dots) },
        label = { Text(DOT, style = CodeTextStyle, fontWeight = FontWeight.Bold) },
        modifier = Modifier.semantics { contentDescription = description },
    )
}

/**
 * The first [shown] characters of the text in cells. Characters from [freshFrom] on are drawn in
 * the "changed" color. [mark] is the offset of a cell to outline in the error color.
 */
@Composable
private fun CharGrid(
    index: CharGridIndex,
    shown: Int,
    freshFrom: Int,
    cursor: Boolean,
    dots: Boolean,
    mark: Int?,
    focusKey: Any?,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val cellW = with(density) { CELL_WIDTH.toPx() }
    val cellH = with(density) { CELL_HEIGHT.toPx() }
    val pad = with(density) { GRID_PADDING.toPx() }
    val measurer = rememberTextMeasurer()
    val glyphs = remember(measurer) { GlyphCache(measurer, CodeTextStyle.copy(fontSize = GLYPH_SIZE)) }

    val colors = MaterialTheme.colorScheme
    val ink = colors.onSurface
    val faint = colors.onSurfaceVariant
    val border = colors.outlineVariant
    val fresh = LocalCodeColors.current.changedValue
    val onFresh = LocalCodeColors.current.onChangedValue
    val cursorColor = colors.primary
    val markColor = colors.error

    val rows = index.rowsAt(shown)
    val cols = index.colsAt(shown)
    val cursorCell = index.cellOf(shown)
    val markCell = mark?.takeIf { it <= shown }?.let { index.cellOf(it) }
    val focusCell = markCell ?: cursorCell
    val focus = Rect(
        pad + focusCell.col * cellW,
        pad + focusCell.row * cellH,
        pad + (focusCell.col + 1) * cellW,
        pad + (focusCell.row + 1) * cellH,
    ).inflate(pad)

    PanCanvas(
        contentWidth = cols * cellW + 2 * pad,
        contentHeight = rows * cellH + 2 * pad,
        focus = focus,
        focusKey = focusKey,
        modifier = modifier,
    ) { visible ->
        val thin = 1.dp.toPx()
        val thick = 2.dp.toPx()
        val firstRow = ((visible.top - pad) / cellH).toInt().coerceAtLeast(0)
        val lastRow = ((visible.bottom - pad) / cellH).toInt().coerceAtMost(rows - 1)
        val firstCol = ((visible.left - pad) / cellW).toInt().coerceAtLeast(0)
        val lastVisibleCol = ((visible.right - pad) / cellW).toInt()
        for (row in firstRow..lastRow) {
            val start = index.lineStart(row)
            val lineEnd = index.lineEnd(row)
            // The characters of this row that are printed so far.
            val end = minOf(lineEnd, shown)
            val top = pad + row * cellH
            for (col in firstCol..minOf(lastVisibleCol, end - start - 1)) {
                val offset = start + col
                val left = pad + col * cellW
                val isFresh = offset >= freshFrom
                if (isFresh) drawRect(fresh, Offset(left, top), Size(cellW, cellH))
                drawRect(border, Offset(left, top), Size(cellW, cellH), style = Stroke(thin))
                when (val c = index.text[offset]) {
                    ' ' -> if (dots) glyph(glyphs[DOT], faint, left, top, cellW, cellH)
                    '\t' -> if (dots) glyph(glyphs[TAB], faint, left, top, cellW, cellH)
                    else -> glyph(glyphs[c.toString()], if (isFresh) onFresh else ink, left, top, cellW, cellH)
                }
            }
            // The line end, once it is printed, sits in the cell after the last character.
            if (lineEnd < shown) {
                val left = pad + (lineEnd - start) * cellW
                val isFresh = lineEnd >= freshFrom
                if (isFresh) drawRect(fresh, Offset(left, top), Size(cellW, cellH))
                if (dots) glyph(glyphs[LINE_END], if (isFresh) onFresh else faint, left, top, cellW, cellH)
            }
        }
        if (cursor) outline(cursorCell, cursorColor, pad, cellW, cellH, thick)
        if (markCell != null) outline(markCell, markColor, pad, cellW, cellH, thick)
    }
}

private fun DrawScope.glyph(text: TextLayoutResult, color: Color, left: Float, top: Float, cellW: Float, cellH: Float) {
    drawText(text, color, Offset(left + (cellW - text.size.width) / 2f, top + (cellH - text.size.height) / 2f))
}

private fun DrawScope.outline(cell: CharCell, color: Color, pad: Float, cellW: Float, cellH: Float, width: Float) {
    drawRect(color, Offset(pad + cell.col * cellW, pad + cell.row * cellH), Size(cellW, cellH), style = Stroke(width))
}
