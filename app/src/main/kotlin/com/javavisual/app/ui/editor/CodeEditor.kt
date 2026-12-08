package com.javavisual.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.javavisual.app.ui.lesson.feedback.DiagnosticsList
import com.javavisual.app.ui.settings.LocalAppSettings
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.Span
import com.javavisual.trace.Token

/**
 * The editor's text at the font size of the settings. Every line is exactly as high as the
 * next, in the header, the field, the footer and the gutter, so the line numbers stay next
 * to their lines: 20 sp for the default 14 sp, and in the same proportion for other sizes.
 */
internal fun editorTextStyle(fontSp: Int): TextStyle = CodeTextStyle.copy(
    fontSize = fontSp.sp,
    lineHeight = (fontSp * LINE_HEIGHT_PER_FONT).sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private const val LINE_HEIGHT_PER_FONT = 20f / 14f

/**
 * Code is typed exactly as the keys say: no capital letters by themselves, no corrections,
 * no word suggestions.
 *
 * The password keyboard is the one kind every keyboard app obeys in this. With
 * `KeyboardType.Ascii` and `autoCorrectEnabled = false` the Pixel 6 keyboard still turned
 * `i` into `I` and `args` into `ARGS`. The text stays readable: hiding it would be the job of
 * a password transformation, and the field uses [Highlight] instead.
 */
internal val EditorKeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Password,
)

private val END_ROOM = 48.dp
private val MAX_DIAGNOSTICS_HEIGHT = 132.dp

/**
 * The code editor (ARCHITECTURE section 12), for the Lab and for lessons.
 *
 * [header] and [footer] are the fixed lines around the learner's text, shown dimmed. The
 * learner's text is stored without the wrapper's indentation and drawn [indent] characters to
 * the right; line numbers and diagnostics are those of the assembled program, in which the
 * first editable line is [firstLineNumber].
 *
 * Nothing here knows the language: symbols and indentation come from [profile], colors from
 * [tokenize].
 */
@Composable
fun CodeEditor(
    state: EditorState,
    profile: EditorProfile,
    tokenize: (String) -> List<Token>,
    diagnostics: List<Diagnostic>,
    header: String,
    footer: String,
    firstLineNumber: Int,
    indent: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalCodeColors.current
    val fontSp = LocalAppSettings.current.editorFontSp
    val plainStyle = remember(fontSp) { editorTextStyle(fontSp) }
    val style = plainStyle.copy(color = colors.identifier)
    val dimmed = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val charWidth = remember(measurer, style, density) { measurer.measure("0", style).size.width.toFloat() }

    val headerText = remember(header) { header.removeSuffix("\n") }
    val footerText = remember(footer) { footer.removeSuffix("\n") }
    val text = state.text
    val numbers = remember(text, headerText, footerText, firstLineNumber) {
        val first = firstLineNumber - lineCount(headerText)
        val count = lineCount(headerText) + text.count { it == '\n' } + 1 + lineCount(footerText)
        (first until first + count).joinToString("\n")
    }
    val marks = remember(diagnostics, text, firstLineNumber, indent) {
        diagnostics.mapNotNull { fieldRange(it.span, text, firstLineNumber, indent) }
    }
    val highlight = remember(tokenize, colors) { Highlight(tokenize, colors) }

    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val cursorInView = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewportWidth by remember { mutableIntStateOf(0) }
    var viewportHeight by remember { mutableIntStateOf(0) }

    val sideways = rememberScrollState()
    val indentPx = indent * charWidth
    // The text the sideways scroll was last settled for.
    val settled = remember { arrayOf(text) }

    // The cursor stays in sight: after typing, after a cursor key, after a tap on a message,
    // and when the keyboard opens and takes half of the room.
    val selection = state.value.selection
    LaunchedEffect(selection, layout, viewportWidth, viewportHeight, focused) {
        val measured = layout ?: return@LaunchedEffect
        // Still the layout of the text before this change: the new one starts this again.
        if (measured.layoutInput.text.text != text) return@LaunchedEffect
        val cursor = measured.getCursorRect(selection.end.coerceIn(0, text.length))
        val place = Rect(cursor.left - 2 * charWidth, cursor.top, cursor.right + 4 * charWidth, cursor.bottom)
        // After an edit, an undo or a redo the code goes back to the start of the lines when
        // the cursor can be seen from there. Without this, removing a long line left the
        // view where the shorter text ends, a few characters to the right, with the cursor
        // in sight and so with nothing to bring it back.
        if (settled[0] != text) {
            settled[0] = text
            if (startsInView(indentPx + place.right, viewportWidth)) sideways.scrollTo(0)
        }
        if (focused) cursorInView.bringIntoView(place)
    }

    fun edit(move: () -> Unit) {
        focus.requestFocus()
        keyboard?.show()
        move()
    }

    Column(modifier) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .onSizeChanged { viewportHeight = it.height }
                // A tap on the empty room under the code starts typing at the end.
                .pointerInput(state) { detectTapGestures { edit(state::moveToEnd) } },
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
            ) {
                Text(
                    numbers,
                    style = plainStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    softWrap = false,
                    modifier = Modifier.padding(start = 8.dp, end = 10.dp),
                )
                Column(
                    Modifier
                        .weight(1f)
                        .onSizeChanged { viewportWidth = it.width }
                        .horizontalScroll(sideways),
                ) {
                    if (headerText.isNotEmpty()) Text(headerText, style = plainStyle, color = dimmed, softWrap = false)
                    BasicTextField(
                        value = state.value,
                        onValueChange = state::onValueChange,
                        modifier = Modifier
                            // Without a limit on its width the text never wraps; this keeps a short
                            // text as wide as the screen, so a tap to the right of a line still lands.
                            .widthIn(min = with(density) { viewportWidth.toDp() })
                            .padding(start = with(density) { indentPx.toDp() }, end = END_ROOM)
                            .focusRequester(focus)
                            .onFocusChanged { focused = it.isFocused }
                            .bringIntoViewRequester(cursorInView)
                            .drawBehind {
                                val measured = layout ?: return@drawBehind
                                for ((from, to) in marks) wavyUnderline(measured, from, to, charWidth, colors.errorUnderline)
                            },
                        textStyle = style,
                        keyboardOptions = EditorKeyboardOptions,
                        visualTransformation = highlight,
                        onTextLayout = { layout = it },
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    )
                    if (footerText.isNotEmpty()) Text(footerText, style = plainStyle, color = dimmed, softWrap = false)
                }
            }
        }
        if (diagnostics.isNotEmpty()) {
            HorizontalDivider()
            DiagnosticsList(
                diagnostics = diagnostics,
                onSelect = { chosen ->
                    edit { state.moveTo(chosen.span.startLine - firstLineNumber + 1, chosen.span.startCol - indent) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = MAX_DIAGNOSTICS_HEIGHT)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        SymbolRow(state, profile.symbolKeys, snippets = profile.snippetKeys)
    }
}

private fun lineCount(text: String): Int = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1

/**
 * True when a place that ends [right] pixels from the start of the lines can be seen in a
 * view [viewportWidth] pixels wide that is not scrolled sideways.
 */
internal fun startsInView(right: Float, viewportWidth: Int): Boolean = viewportWidth > 0 && right <= viewportWidth

/**
 * Where a span of the assembled program lies in the editor's own [text]: the offsets of its
 * start and end. Lines are counted from [firstLineNumber] and columns are moved left by
 * [indent]. Null when the span starts outside the editable lines.
 */
internal fun fieldRange(span: Span, text: String, firstLineNumber: Int, indent: Int): Pair<Int, Int>? {
    val starts = ArrayList<Int>()
    starts.add(0)
    for (i in text.indices) if (text[i] == '\n') starts.add(i + 1)

    val startLine = span.startLine - firstLineNumber + 1
    if (startLine !in 1..starts.size) return null

    fun at(line: Int, col: Int): Int {
        if (line > starts.size) return text.length
        val lineStart = starts[line - 1]
        return (lineStart + col - 1 - indent).coerceIn(lineStart, Indent.lineEnd(text, lineStart))
    }
    val from = at(startLine, span.startCol)
    return from to maxOf(from, at(span.endLine - firstLineNumber + 1, span.endCol))
}

/** How many characters wide the mark for a place with no width is. */
private const val GAP_MARK_CHARS = 2
private const val GAP_BOX_ALPHA = 0.4f

/**
 * A wavy line under the characters [from] to [to].
 *
 * A place with no width (a missing `;` at the end of a line) has no character to underline.
 * It gets a filled box as high as the line and [GAP_MARK_CHARS] characters wide, where the
 * missing piece belongs, with a thicker wavy line under it. [charWidth] is one character.
 */
private fun DrawScope.wavyUnderline(layout: TextLayoutResult, from: Int, to: Int, charWidth: Float, color: Color) {
    val length = layout.layoutInput.text.length
    val start = from.coerceIn(0, length)
    val end = to.coerceIn(start, length)
    val firstLine = layout.getLineForOffset(start)
    val lastLine = layout.getLineForOffset(end)
    val half = 2.5.dp.toPx()
    val height = 2.dp.toPx()

    for (line in firstLine..lastLine) {
        val lineFrom = maxOf(start, layout.getLineStart(line))
        val lineTo = minOf(end, layout.getLineEnd(line, visibleEnd = true))
        // A span that ends at the start of a line marks nothing on that line.
        if (line > firstLine && lineTo <= lineFrom) continue
        val gap = lineTo <= lineFrom
        val left = layout.getHorizontalPosition(lineFrom, usePrimaryDirection = true)
        val right = if (gap) left + GAP_MARK_CHARS * charWidth else maxOf(layout.getHorizontalPosition(lineTo, usePrimaryDirection = true), left + charWidth)
        val base = layout.getLineBottom(line) - height
        if (gap) {
            val top = layout.getLineTop(line)
            drawRoundRect(
                color.copy(alpha = GAP_BOX_ALPHA),
                topLeft = Offset(left, top),
                size = Size(right - left, layout.getLineBottom(line) - top),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }

        val path = Path()
        path.moveTo(left, base)
        var x = left
        var up = false
        while (x < right) {
            x = minOf(x + half, right)
            path.lineTo(x, if (up) base else base + height)
            up = !up
        }
        drawPath(path, color, style = Stroke(width = (if (gap) 2.5 else 1.5).dp.toPx()))
    }
}
