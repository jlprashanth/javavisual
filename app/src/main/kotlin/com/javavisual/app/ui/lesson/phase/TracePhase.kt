package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.editor.EditorKeyboardOptions
import com.javavisual.app.ui.lesson.TraceUi
import com.javavisual.app.ui.theme.CodeTextStyle

private const val CODE_WEIGHT = 0.42f
private val CELL_HEIGHT = 40.dp
private val ROW_HEAD_WIDTH = 36.dp

/**
 * Trace: the learner fills a dry-run table by hand, one row per step the prompt names. The
 * cells already filled show the form. A wrong table brings the first wrong cell, the reminder
 * for its column and a replay at that row's step; the right value is never written out.
 */
@Composable
fun TracePhase(
    trace: TraceUi,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: (cells: List<List<String>>) -> Unit,
    onGoOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        ItemHeader(
            label = if (trace.onClosing) stringResource(R.string.phase_trace) else stringResource(R.string.trace_table, trace.page + 1, trace.count),
            canGoBack = trace.page > 0,
            canGoNext = trace.canGoNext,
            showNext = !trace.onClosing,
            onPrevious = onPrevious,
            onNext = onNext,
        )
        HorizontalDivider()
        if (trace.onClosing) {
            PhaseClosing(
                done = stringResource(R.string.lesson_phase_done, stringResource(R.string.phase_trace)),
                goOn = stringResource(R.string.lesson_go_on, stringResource(R.string.phase_fix)),
                complete = trace.complete,
                canGoOn = trace.nextPhaseOpen,
                onGoOn = onGoOn,
                modifier = Modifier.weight(1f),
            )
            return@Column
        }
        if (trace.solved) SolvedLine()
        Text(trace.prompt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        StaticCode(trace.code, Modifier.fillMaxWidth().weight(CODE_WEIGHT))
        HorizontalDivider()
        if (trace.code == null) {
            Box(Modifier.weight(1f - CODE_WEIGHT)) {}
            return@Column
        }
        // What the learner has typed belongs to the table: a new table starts empty.
        key(trace.itemId) {
            val columns = trace.columns.size
            val typed = rememberSaveable(saver = CellsSaver) { List(trace.cells.size * columns) { "" }.toMutableStateList() }
            val focus = LocalFocusManager.current
            Table(trace, typed, Modifier.fillMaxWidth().weight(1f - CODE_WEIGHT))
            Button(
                onClick = {
                    focus.clearFocus()
                    onSubmit(List(trace.cells.size) { r -> List(columns) { c -> typed.getOrElse(r * columns + c) { "" } } })
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.lesson_check))
            }
        }
    }
}

private val CellsSaver = listSaver<SnapshotStateList<String>, String>(save = { it.toList() }, restore = { it.toMutableStateList() })

@Composable
private fun Table(trace: TraceUi, typed: SnapshotStateList<String>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val columns = trace.columns.size
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.trace_row_head), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, modifier = Modifier.width(ROW_HEAD_WIDTH))
            for (column in trace.columns) {
                Text(column, style = CodeTextStyle, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        for ((r, row) in trace.cells.withIndex()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text((r + 1).toString(), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.width(ROW_HEAD_WIDTH))
                for ((c, given) in row.withIndex()) {
                    val cell = Modifier.weight(1f).height(CELL_HEIGHT)
                    if (given != null) {
                        Box(contentAlignment = Alignment.Center, modifier = cell.background(scheme.surfaceVariant, MaterialTheme.shapes.extraSmall)) {
                            Text(given, style = CodeTextStyle, color = scheme.onSurfaceVariant, maxLines = 1)
                        }
                    } else {
                        val at = r * columns + c
                        val name = stringResource(R.string.trace_cell, r + 1, trace.columns[c])
                        val last = r == trace.cells.lastIndex && c == row.lastIndex
                        Box(contentAlignment = Alignment.Center, modifier = cell.border(1.dp, scheme.outline, MaterialTheme.shapes.extraSmall)) {
                            BasicTextField(
                                value = typed[at],
                                onValueChange = { typed[at] = it.replace("\n", "") },
                                singleLine = true,
                                textStyle = CodeTextStyle.copy(color = scheme.onSurface, textAlign = TextAlign.Center),
                                keyboardOptions = EditorKeyboardOptions.copy(imeAction = if (last) ImeAction.Done else ImeAction.Next),
                                cursorBrush = SolidColor(scheme.primary),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).semantics { contentDescription = name },
                            )
                        }
                    }
                }
            }
        }
    }
}
