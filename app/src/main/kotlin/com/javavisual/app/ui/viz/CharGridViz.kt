package com.javavisual.app.ui.viz

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.R
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Trace
import com.javavisual.trace.viz.VizSpec
import kotlin.math.floor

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
 *
 * [line] and [column] (both from 1) name that cell when the caller knows it: the place where
 * the outputs first differ as the tests compare them, which do not count blanks at the end of
 * a line. With 0 it is the first character that differs.
 */
@Composable
fun CharGridCompare(
    expected: String,
    actual: String,
    modifier: Modifier = Modifier,
    dotsDefault: Boolean = false,
    line: Int = 0,
    column: Int = 0,
) {
    val expectedIndex = remember(expected) { buildCharGrid(expected) }
    val actualIndex = remember(actual) { buildCharGrid(actual) }
    val (expectedMark, actualMark) = remember(expectedIndex, actualIndex, line, column) { compareMarks(expectedIndex, actualIndex, line, column) }
    var dots by rememberSaveable { mutableStateOf(dotsDefault) }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GridTitle(stringResource(R.string.viz_chars_expected), Modifier.weight(1f))
            DotsSwitch(dots, onChange = { dots = it })
        }
        CharGrid(expectedIndex, expected.length, expected.length, cursor = false, dots = dots, mark = expectedMark, focusKey = expectedMark, modifier = Modifier.fillMaxWidth().weight(1f))
        GridTitle(stringResource(R.string.viz_chars_actual), Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        CharGrid(actualIndex, actual.length, actual.length, cursor = false, dots = dots, mark = actualMark, focusKey = actualMark, modifier = Modifier.fillMaxWidth().weight(1f))
    }
}

/** The most rows of each grid [charGridCompareHeight] makes room for; more rows pan inside the grid. */
private const val COMPARE_MAX_ROWS = 10

/**
 * The height [CharGridCompare] needs to show both outputs with all their lines (up to [COMPARE_MAX_ROWS] each): the line with
 * the dots switch, the two titles and two grids as tall as the longer output. The page that holds it scrolls when it is taller
 * than the room it has.
 */
fun charGridCompareHeight(expected: String, actual: String): Dp {
    val rows = maxOf(buildCharGrid(expected).rowsAt(expected.length), buildCharGrid(actual).rowsAt(actual.length), 1)
    val grid = CELL_HEIGHT * minOf(rows, COMPARE_MAX_ROWS) + GRID_PADDING * 2
    return COMPARE_HEADER_HEIGHT + COMPARE_TITLE_HEIGHT + grid * 2
}

private val COMPARE_HEADER_HEIGHT = 48.dp
private val COMPARE_TITLE_HEIGHT = 28.dp

/**
 * The cell to outline in the expected grid and in the actual one. A place named by [line] and
 * [column] (from 1) is the same cell in both. Without one it is the cell of the first
 * character that differs, and none when the texts are the same.
 */
internal fun compareMarks(expected: CharGridIndex, actual: CharGridIndex, line: Int, column: Int): Pair<CharCell?, CharCell?> {
    if (line >= 1 && column >= 1) return CharCell(line - 1, column - 1).let { it to it }
    val offset = firstDifference(expected.text, actual.text) ?: return null to null
    return expected.cellOf(offset) to actual.cellOf(offset)
}

/** The line above the input grid: its label, the dots switch and the button beside them. */
private val INPUT_HEADER_HEIGHT = 56.dp

/**
 * The height [CharGridInput] needs to show [rows] rows at once, with the line above the grid
 * and its outer padding.
 */
fun gridInputHeight(rows: Int): Dp = INPUT_HEADER_HEIGHT + CELL_HEIGHT * rows + GRID_PADDING * 2 + 8.dp

/**
 * Input mode: a grid the learner types the expected output into. Typing goes in at the outlined
 * cell; a tap on the grid moves that cell and opens the keyboard. The dots switch is the same
 * as in the other modes.
 *
 * With [correct] the text was a right answer (M18): it is outlined in green under a check
 * mark, and can no longer be changed.
 */
@Composable
fun CharGridInput(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    dotsDefault: Boolean = false,
    correct: Boolean = false,
    /** Shown at the end of the line above the grid, so that a button costs the grid no height. */
    action: @Composable () -> Unit = {},
) {
    var value by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    if (value.text != text) value = TextFieldValue(text, TextRange(text.length))
    val index = remember(text) { buildCharGrid(text) }
    var dots by rememberSaveable { mutableStateOf(dotsDefault) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val cursorAt = value.selection.start.coerceIn(0, text.length)

    val green = LocalCodeColors.current.correct
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = INPUT_HEADER_HEIGHT - 8.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (correct) "✓ " + stringResource(R.string.predict_correct) else stringResource(R.string.viz_chars_type_here),
                style = if (correct) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                color = if (correct) green else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            DotsSwitch(dots, onChange = { dots = it })
            action()
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).border(
                if (correct) 2.dp else 1.dp,
                if (correct) green else MaterialTheme.colorScheme.outlineVariant,
            ),
        ) {
            if (!correct) {
                // The keyboard needs a text field to type into. It is not seen; the grid shows its text.
                BasicTextField(
                    value = value,
                    onValueChange = { changed ->
                        value = changed
                        if (changed.text != text) onTextChange(changed.text)
                    },
                    keyboardOptions = GridKeyboardOptions,
                    modifier = Modifier.size(1.dp).alpha(0f).focusRequester(focus),
                )
            }
            CharGrid(
                index, text.length, text.length, cursor = !correct, dots = dots, mark = null, focusKey = cursorAt,
                modifier = Modifier.fillMaxSize(),
                cursorAt = cursorAt,
                onTap = if (correct) {
                    null
                } else {
                    { cell ->
                        value = value.copy(selection = TextRange(index.offsetAt(cell.row, cell.col)))
                        focus.requestFocus()
                        keyboard?.show()
                    }
                },
            )
        }
    }
}

/** No suggestions and no capital letters by itself: what is typed is what goes into the grid. */
private val GridKeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Password,
)

/** The place in the text that a tap on the cell ([row], [col]) means: on that line, at most at its end. */
internal fun CharGridIndex.offsetAt(row: Int, col: Int): Int {
    val line = row.coerceIn(0, rowsAt(text.length) - 1)
    return (lineStart(line) + col.coerceAtLeast(0)).coerceAtMost(lineEnd(line))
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
 * the "changed" color. [mark] is a cell to outline in the error color; it may lie outside the
 * text, where an output ended too early.
 */
@Composable
private fun CharGrid(
    index: CharGridIndex,
    shown: Int,
    freshFrom: Int,
    cursor: Boolean,
    dots: Boolean,
    mark: CharCell?,
    focusKey: Any?,
    modifier: Modifier,
    /** Where the cursor cell is. Input mode moves it; everywhere else it follows the text. */
    cursorAt: Int = shown,
    onTap: ((CharCell) -> Unit)? = null,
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

    val textRows = index.rowsAt(shown)
    // The grid is as large as the text, and larger when the marked cell lies outside it.
    val rows = maxOf(textRows, (mark?.row ?: 0) + 1)
    val cols = maxOf(index.colsAt(shown), (mark?.col ?: 0) + 1)
    val cursorCell = index.cellOf(cursorAt)
    val markCell = mark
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
        onTap = onTap?.let { tap ->
            { at -> tap(CharCell(floor((at.y - pad) / cellH).toInt(), floor((at.x - pad) / cellW).toInt())) }
        },
    ) { visible ->
        val thin = 1.dp.toPx()
        val thick = 2.dp.toPx()
        val firstRow = ((visible.top - pad) / cellH).toInt().coerceAtLeast(0)
        val lastRow = ((visible.bottom - pad) / cellH).toInt().coerceAtMost(textRows - 1)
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
