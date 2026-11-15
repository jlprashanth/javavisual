package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.editor.EditorKeyboardOptions
import com.javavisual.app.ui.lesson.CodeView
import com.javavisual.app.ui.lesson.PredictUi
import com.javavisual.app.ui.player.CodePane
import com.javavisual.app.ui.settings.LocalAppSettings
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.app.ui.viz.CharGridInput
import com.javavisual.lesson.model.InputKind
import com.javavisual.trace.Span

/** Share of the height the code gets on a question page; the choices or the grid get the rest. */
private const val CODE_WEIGHT = 0.5f

/** The same when the answer is a grid, which needs the room more. */
private const val GRID_CODE_WEIGHT = 0.4f

/**
 * Predict: the learner says what a program will do before seeing it run. One question at a
 * time; a right answer brings the next one, a wrong answer brings the explanation and a replay.
 * After the last question comes a closing page.
 */
@Composable
fun PredictPhase(
    predict: PredictUi,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: (answer: String) -> Unit,
    onGoOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        ItemHeader(
            label = if (predict.onClosing) stringResource(R.string.phase_predict) else stringResource(R.string.predict_question, predict.page + 1, predict.count),
            canGoBack = predict.page > 0,
            canGoNext = predict.canGoNext,
            showNext = !predict.onClosing,
            onPrevious = onPrevious,
            onNext = onNext,
        )
        HorizontalDivider()
        if (predict.onClosing) {
            PhaseClosing(
                done = stringResource(R.string.lesson_phase_done, stringResource(R.string.phase_predict)),
                goOn = stringResource(R.string.lesson_go_on, stringResource(R.string.phase_trace)),
                complete = predict.complete,
                canGoOn = predict.nextPhaseOpen,
                onGoOn = onGoOn,
                modifier = Modifier.weight(1f),
            )
            return@Column
        }
        PredictQuestion(predict.itemId, predict.prompt, predict.code, predict.input, predict.options, predict.solved, enabled = true, onSubmit = onSubmit)
    }
}

/**
 * One question: the prompt, the program, and the way to answer it (a choice, one typed line,
 * or the character grid) with Check. Shared with the warm-up, which asks a predict question
 * of an earlier lesson. With [enabled] false nothing can be checked.
 */
@Composable
internal fun ColumnScope.PredictQuestion(
    itemId: String,
    prompt: String,
    code: CodeView?,
    input: InputKind,
    options: List<String>,
    solved: Boolean,
    enabled: Boolean,
    onSubmit: (answer: String) -> Unit,
) {
    val dotsDefault = LocalAppSettings.current.dotsDefault
    // What the learner has entered belongs to the question: a new question starts empty.
    key(itemId) {
        var answer by rememberSaveable { mutableStateOf("") }
        val focus = LocalFocusManager.current
        val grid = input == InputKind.GRID
        val canCheck = enabled && code != null && answer.isNotBlank()
        val check = {
            focus.clearFocus()
            onSubmit(answer)
        }
        if (solved) SolvedLine()
        Text(prompt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        StaticCode(code, Modifier.fillMaxWidth().weight(if (grid) GRID_CODE_WEIGHT else CODE_WEIGHT))
        HorizontalDivider()
        when (input) {
            InputKind.CHOICE -> Choices(options, answer, onPick = { answer = it }, modifier = Modifier.fillMaxWidth().weight(1f - CODE_WEIGHT))
            InputKind.TEXT -> OutlinedTextField(
                value = answer,
                onValueChange = { answer = it.replace("\n", "") },
                singleLine = true,
                textStyle = CodeTextStyle,
                keyboardOptions = EditorKeyboardOptions,
                label = { Text(stringResource(R.string.predict_your_answer)) },
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
            // With the keyboard open there is little height: Check sits beside the dots switch.
            InputKind.GRID -> CharGridInput(
                answer,
                onTextChange = { answer = it },
                modifier = Modifier.fillMaxWidth().weight(1f - GRID_CODE_WEIGHT).padding(vertical = 4.dp),
                dotsDefault = dotsDefault,
                action = {
                    Button(onClick = check, enabled = canCheck) {
                        Text(stringResource(R.string.lesson_check))
                    }
                },
            )
        }
        if (!grid) {
            Button(onClick = check, enabled = canCheck, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.lesson_check))
            }
        }
    }
}

/** The options of a choice, two side by side. An output keeps its lines. */
@Composable
private fun Choices(options: List<String>, picked: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.verticalScroll(rememberScrollState()).padding(12.dp),
    ) {
        for (pair in options.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (option in pair) {
                    val selected = option == picked
                    val scheme = MaterialTheme.colorScheme
                    Surface(
                        color = if (selected) scheme.primaryContainer else scheme.surface,
                        contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).selectable(selected = selected, role = Role.RadioButton, onClick = { onPick(option) }),
                    ) {
                        Text(option, style = CodeTextStyle, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                    }
                }
                if (pair.size == 1) Column(Modifier.weight(1f)) {}
            }
        }
    }
}

// ---- Shared with Trace ----

/** Which question or table this is, with Back and Next. */
@Composable
internal fun ItemHeader(label: String, canGoBack: Boolean, canGoNext: Boolean, showNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onPrevious, enabled = canGoBack) {
            Text(stringResource(R.string.watch_previous))
        }
        if (showNext) {
            Button(onClick = onNext, enabled = canGoNext) {
                Text(stringResource(R.string.watch_next))
            }
        }
    }
}

/** The item's program as the learner knows it from Watch: colored, the wrapper dimmed, no line marked. */
@Composable
internal fun StaticCode(code: CodeView?, modifier: Modifier = Modifier) {
    if (code == null) {
        Column(modifier) {}
        return
    }
    CodePane(code.source, line = 0, span = NO_SPAN, tokens = code.tokens, editableLines = code.editableLines, modifier = modifier)
}

private val NO_SPAN = Span(0, 0, 0, 0)

/** Said on the page that follows a right answer. No more than this. */
@Composable
internal fun SolvedLine() {
    Text(
        stringResource(R.string.lesson_correct),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
    )
}

/** The page after the last item of a phase. */
@Composable
internal fun PhaseClosing(done: String, goOn: String, complete: Boolean, canGoOn: Boolean, onGoOn: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth().padding(16.dp)) {
        if (complete) Text(done, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onGoOn, enabled = canGoOn) {
            Text(goOn)
        }
    }
}
