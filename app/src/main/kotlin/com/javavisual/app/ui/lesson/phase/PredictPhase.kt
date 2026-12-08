package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.javavisual.app.ui.theme.LocalCodeColors
import com.javavisual.app.ui.viz.gridInputHeight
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
 * time; a right answer is marked right and waits for Next, a wrong answer brings the
 * explanation and a replay. After the last question comes a closing page.
 */
@Composable
fun PredictPhase(
    predict: PredictUi,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: (answer: String) -> Unit,
    onNextQuestion: () -> Unit,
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
        PredictQuestion(
            predict.itemId, predict.prompt, predict.code, predict.input, predict.options,
            enabled = true, onSubmit = onSubmit, solved = predict.solved, onNext = onNextQuestion,
        )
    }
}

/**
 * One question: the prompt, the program, and the way to answer it (a choice, one typed line,
 * or the character grid) with Check. Shared with the warm-up, which asks a predict question
 * of an earlier lesson. With [enabled] false nothing can be checked.
 *
 * [solved] is the right answer just given (M18): it is shown marked right in green with a
 * check mark, nothing can be changed, and Next ([onNext]) stands where Check was.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.PredictQuestion(
    itemId: String,
    prompt: String,
    code: CodeView?,
    input: InputKind,
    options: List<String>,
    enabled: Boolean,
    onSubmit: (answer: String) -> Unit,
    solved: String? = null,
    onNext: () -> Unit = {},
) {
    val dotsDefault = LocalAppSettings.current.dotsDefault
    // What the learner has entered belongs to the question: a new question starts empty.
    key(itemId) {
        var answer by rememberSaveable { mutableStateOf("") }
        val focus = LocalFocusManager.current
        val grid = input == InputKind.GRID
        val right = solved != null
        // The answer that was marked right is what stays on screen.
        val shown = solved ?: answer
        val canCheck = enabled && !right && code != null && answer.isNotBlank()
        val check = {
            focus.clearFocus()
            onSubmit(answer)
        }
        val green = LocalCodeColors.current.correct
        val imeOpen = WindowInsets.isImeVisible
        Text(prompt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
        if (grid) {
            // With the keyboard open the grid takes the room every row of the answer needs (FEEDBACK.md).
            GridQuestion(
                code = code,
                text = shown,
                onTextChange = { answer = it },
                dotsDefault = dotsDefault,
                right = right,
                imeOpen = imeOpen,
                action = {
                    if (right) {
                        Button(onClick = onNext, modifier = Modifier.testTag(NEXT_TAG)) { Text(stringResource(R.string.watch_next)) }
                    } else {
                        Button(onClick = check, enabled = canCheck) { Text(stringResource(R.string.lesson_check)) }
                    }
                },
            )
        } else {
            StaticCode(code, Modifier.fillMaxWidth().weight(CODE_WEIGHT))
            HorizontalDivider()
            when (input) {
                InputKind.CHOICE -> Choices(
                    options, shown, right,
                    onPick = { if (!right) answer = it },
                    modifier = Modifier.fillMaxWidth().weight(1f - CODE_WEIGHT),
                )
                else -> OutlinedTextField(
                    value = shown,
                    onValueChange = { if (!right) answer = it.replace("\n", "") },
                    readOnly = right,
                    singleLine = true,
                    textStyle = CodeTextStyle,
                    keyboardOptions = EditorKeyboardOptions,
                    label = { Text(stringResource(R.string.predict_your_answer)) },
                    trailingIcon = if (right) ({ CheckMark(green) }) else null,
                    colors = if (right) {
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = green, unfocusedBorderColor = green,
                            focusedLabelColor = green, unfocusedLabelColor = green,
                        )
                    } else {
                        OutlinedTextFieldDefaults.colors()
                    },
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
            }
            if (right) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    CheckMark(green)
                    Text(stringResource(R.string.predict_correct), style = MaterialTheme.typography.titleSmall, color = green, modifier = Modifier.weight(1f))
                    Button(onClick = onNext, modifier = Modifier.testTag(NEXT_TAG)) { Text(stringResource(R.string.watch_next)) }
                }
            } else {
                Button(onClick = check, enabled = canCheck, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.lesson_check))
                }
            }
        }
    }
}

/** Test tag of the Next button under a question answered right. */
internal const val NEXT_TAG = "predict-next"

/** The least height the code keeps above a grid while the keyboard is open: about three lines. */
private val MIN_CODE_HEIGHT = 72.dp

/**
 * The code and the character grid of a grid question. Without the keyboard they share the
 * height as before. With it open, the grid first gets the room all rows of the answer need
 * (plus one for the next line), the code keeps at least [MIN_CODE_HEIGHT] and scrolls; an
 * answer too tall even then can be dragged within the grid.
 */
@Composable
private fun ColumnScope.GridQuestion(
    code: CodeView?,
    text: String,
    onTextChange: (String) -> Unit,
    dotsDefault: Boolean,
    right: Boolean,
    imeOpen: Boolean,
    action: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        val total = maxHeight
        val rows = text.count { it == '\n' } + 2
        val wanted = gridInputHeight(rows)
        val gridHeight = when {
            !imeOpen -> total * (1f - GRID_CODE_WEIGHT)
            else -> maxOf(total * (1f - GRID_CODE_WEIGHT), minOf(wanted, total - MIN_CODE_HEIGHT))
        }
        Column(Modifier.fillMaxSize()) {
            StaticCode(code, Modifier.fillMaxWidth().weight(1f))
            HorizontalDivider()
            CharGridInput(
                text,
                onTextChange = onTextChange,
                modifier = Modifier.fillMaxWidth().height(gridHeight).padding(vertical = 4.dp),
                dotsDefault = dotsDefault,
                correct = right,
                action = action,
            )
        }
    }
}

/** A green check mark. */
@Composable
private fun CheckMark(color: Color) {
    Text(CHECK, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
}

private const val CHECK = "\u2713"

/**
 * The options of a choice, two side by side. An output keeps its lines. With [right] the
 * picked option is green with a check mark and the others are locked.
 */
@Composable
private fun Choices(options: List<String>, picked: String, right: Boolean, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val codeColors = LocalCodeColors.current
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.verticalScroll(rememberScrollState()).padding(12.dp),
    ) {
        for (pair in options.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (option in pair) {
                    val selected = option == picked
                    val marked = right && selected
                    val scheme = MaterialTheme.colorScheme
                    Surface(
                        color = when {
                            marked -> codeColors.correctContainer
                            selected -> scheme.primaryContainer
                            else -> scheme.surface
                        },
                        contentColor = when {
                            marked -> codeColors.onCorrectContainer
                            selected -> scheme.onPrimaryContainer
                            right -> scheme.onSurface.copy(alpha = 0.38f)
                            else -> scheme.onSurface
                        },
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            when {
                                marked -> codeColors.correct
                                selected -> scheme.primary
                                else -> scheme.outlineVariant
                            },
                        ),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f).selectable(
                            selected = selected,
                            enabled = !right,
                            role = Role.RadioButton,
                            onClick = { onPick(option) },
                        ),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            if (marked) {
                                CheckMark(codeColors.correct)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(option, style = CodeTextStyle)
                        }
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
