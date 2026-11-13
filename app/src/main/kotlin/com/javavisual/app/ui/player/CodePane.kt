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
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Span

private val PANE_PADDING = 6.dp

/**
 * The program with line numbers. The current line has a filled background, the exact part
 * the step is about is underlined, and the pane scrolls to keep the current line in view.
 */
@Composable
fun CodePane(source: String, line: Int, span: Span, modifier: Modifier = Modifier) {
    val text = remember(source) { source.trimEnd('\n', '\r') }
    val lineStarts = remember(text) { lineStarts(text) }
    val numbers = remember(lineStarts.size) { (1..lineStarts.size).joinToString("\n") }
    val underline = SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Bold, color = LocalCodeColors.current.currentSpan)
    val code = remember(text, span, underline) {
        val (from, to) = offsets(text, lineStarts, span)
        AnnotatedString.Builder(text).apply { if (from < to) addStyle(underline, from, to) }.toAnnotatedString()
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
                color = MaterialTheme.colorScheme.onSurface,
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
