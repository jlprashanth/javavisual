package com.javavisual.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.javavisual.app.ui.theme.CodeColors
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Span
import com.javavisual.trace.Token

private val PANE_PADDING = 6.dp

/**
 * The program with line numbers and the editor's colors. The current line has a filled
 * background, the exact part the step is about is underlined, and the pane scrolls to keep
 * the current line in view.
 *
 * [tokens] are those of [source]; without them the code has one color. Lines outside
 * [editableLines] are the fixed wrapper: they are dimmed and not colored, like the header and
 * the footer of the editor. Null means the whole file is the learner's.
 */
@Composable
fun CodePane(
    source: String,
    line: Int,
    span: Span,
    tokens: List<Token>,
    editableLines: IntRange?,
    modifier: Modifier = Modifier,
) {
    val text = remember(source) { source.trimEnd('\n', '\r') }
    val lineStarts = remember(text) { lineStarts(text) }
    val numbers = remember(lineStarts.size) { (1..lineStarts.size).joinToString("\n") }
    val colors = LocalCodeColors.current
    val dimmed = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val underline = SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Bold, color = colors.currentSpan)
    // Colors and dimming do not change from step to step; only the underline does.
    val colored = remember(text, tokens, editableLines, colors, dimmed) { codeText(text, lineStarts, tokens, editableLines, colors, dimmed) }
    val code = remember(colored, span, underline) {
        val (from, to) = offsets(text, lineStarts, span)
        AnnotatedString.Builder(colored).apply { if (from < to) addStyle(underline, from, to) }.toAnnotatedString()
    }

    val vertical = rememberScrollState()
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    var viewport by remember { mutableIntStateOf(0) }
    val paddingPx = with(LocalDensity.current) { PANE_PADDING.toPx() }
    val lineColor = LocalCodeColors.current.currentLine

    LaunchedEffect(line, layout, viewport) {
        val measured = layout ?: return@LaunchedEffect
        val index = line - 1
        if (viewport == 0 || index !in 0 until measured.lineCount) return@LaunchedEffect
        val top = measured.getLineTop(index) + paddingPx
        val bottom = measured.getLineBottom(index) + paddingPx
        // Only move when the line is out of sight; then put it a third of the way down.
        if (top < vertical.value || bottom > vertical.value + viewport) {
            vertical.animateScrollTo((top - viewport / 3f).toInt().coerceAtLeast(0))
        }
    }

    Box(
        modifier
            .background(MaterialTheme.colorScheme.surface)
            .onSizeChanged { viewport = it.height },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .verticalScroll(vertical)
                .drawBehind {
                    val measured = layout ?: return@drawBehind
                    val index = line - 1
                    if (index in 0 until measured.lineCount) {
                        val top = measured.getLineTop(index) + paddingPx
                        drawRect(lineColor, Offset(0f, top), Size(size.width, measured.getLineBottom(index) + paddingPx - top))
                    }
                }
                .padding(vertical = PANE_PADDING),
        ) {
            Text(
                numbers,
                style = CodeTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = 8.dp, end = 10.dp),
            )
            Text(
                code,
                style = CodeTextStyle,
                color = colors.identifier,
                softWrap = false,
                onTextLayout = { layout = it },
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(end = 12.dp),
            )
        }
    }
}

/**
 * [text] with a color per token on the lines of [editableLines] and the [dimmed] color on
 * every other line. A token that crosses the edge of the editable lines is colored only
 * inside them.
 */
internal fun codeText(
    text: String,
    lineStarts: IntArray,
    tokens: List<Token>,
    editableLines: IntRange?,
    colors: CodeColors,
    dimmed: Color,
): AnnotatedString {
    val builder = AnnotatedString.Builder(text)
    val (from, to) = editableOffsets(text, lineStarts, editableLines)
    if (from > 0) builder.addStyle(SpanStyle(color = dimmed), 0, from)
    if (to < text.length) builder.addStyle(SpanStyle(color = dimmed), to, text.length)
    for (token in tokens) {
        val color = colors.of(token.kind)
        if (color == colors.identifier) continue
        val start = token.start.coerceIn(from, to)
        val end = token.end.coerceIn(start, to)
        if (start < end) builder.addStyle(SpanStyle(color = color), start, end)
    }
    return builder.toAnnotatedString()
}

/** The character range of the lines [editableLines] (1-based); the whole text when it is null. */
internal fun editableOffsets(text: String, lineStarts: IntArray, editableLines: IntRange?): Pair<Int, Int> {
    if (editableLines == null) return 0 to text.length
    if (editableLines.isEmpty() || editableLines.first > lineStarts.size) return 0 to 0
    val from = lineStarts[(editableLines.first - 1).coerceAtLeast(0)]
    val to = if (editableLines.last >= lineStarts.size) text.length else lineStarts[editableLines.last]
    return from to to
}

/** Offset of the first character of each line. */
internal fun lineStarts(text: String): IntArray {
    val starts = ArrayList<Int>()
    starts.add(0)
    for (i in text.indices) if (text[i] == '\n') starts.add(i + 1)
    return starts.toIntArray()
}

/** The character range of a span (1-based lines and columns, end exclusive), kept inside the text. */
internal fun offsets(text: String, lineStarts: IntArray, span: Span): Pair<Int, Int> {
    fun at(line: Int, col: Int): Int {
        if (line < 1) return 0
        if (line > lineStarts.size) return text.length
        return (lineStarts[line - 1] + col - 1).coerceIn(0, text.length)
    }
    return at(span.startLine, span.startCol) to at(span.endLine, span.endCol)
}
