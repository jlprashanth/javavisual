package com.javavisual.app.ui.lesson.phase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.javavisual.app.R
import com.javavisual.app.ui.editor.CodeEditor
import com.javavisual.app.ui.editor.EditorState
import com.javavisual.app.ui.lesson.CodeUi
import com.javavisual.app.ui.lesson.TestsUi
import com.javavisual.app.ui.lesson.feedback.TestResultsList
import com.javavisual.app.ui.settings.LocalAppSettings
import com.javavisual.app.ui.viz.CharGridCompare
import com.javavisual.app.ui.viz.charGridCompareHeight
import com.javavisual.trace.Token

/** What the editor page of Fix and Write asks of the lesson. */
class CodeActions(
    /** Colors for the editor. */
    val tokenize: (String) -> List<Token>,
    /** The editor shows this text now. */
    val onEdited: (text: String) -> Unit,
    /** Run the tests on this text. */
    val onRun: (text: String) -> Unit,
    /** Fix: bring back the code that was given. */
    val onReset: () -> Unit,
    /** Store the draft now. */
    val onSave: () -> Unit,
    val onReplay: () -> Unit,
    /** Back from the result of a run to the editor. */
    val onCloseResult: () -> Unit,
    /** Write: open hint 3, a correct run with its source hidden. */
    val onWatchHint: () -> Unit,
)

/**
 * Fix: a program with one planted bug. The learner reads what it should do, runs it, sees
 * where the output goes wrong, and changes the code until every test passes. Then the lesson
 * says in one line what the bug was.
 */
@Composable
fun FixPhase(code: CodeUi, actions: CodeActions, onGoOn: () -> Unit, modifier: Modifier = Modifier) {
    CodeWorkspace(
        code = code,
        actions = actions,
        modifier = modifier,
        task = { typing ->
            // With the keyboard open the editor needs the room: one line of the story stays.
            Text(
                code.task.joinToString(" "),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = if (typing) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        },
        passed = { result ->
            result.bugWhy?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onGoOn, enabled = result.nextPhaseOpen) {
                    Text(stringResource(R.string.lesson_go_on, stringResource(R.string.phase_write)))
                }
                OutlinedButton(onClick = actions.onCloseResult) {
                    Text(stringResource(R.string.code_back_to_code))
                }
            }
        },
    )
}

// ---- Shared with Write ----

/** The test list is at most this part of the screen's height, and never less than [MIN_TESTS_HEIGHT]; it scrolls beyond that. */
private const val TESTS_PART_OF_SCREEN = 0.3f
private val MIN_TESTS_HEIGHT = 176.dp

/**
 * The page Fix and Write share: the task, Run, and the editor with the fixed lines of the
 * program dimmed around the learner's code. After a run the result takes the editor's place
 * until the learner goes back to the code.
 *
 * [task] is what is asked; `typing` says the keyboard is open and room is short. [passed] is
 * what follows the list of tests when every one of them passed. [tools] stand in the row of
 * Run, after it.
 *
 * The page is the same for every write mode. In `file` mode there are no fixed lines: the
 * editor holds the whole file.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CodeWorkspace(
    code: CodeUi,
    actions: CodeActions,
    modifier: Modifier = Modifier,
    task: @Composable (typing: Boolean) -> Unit,
    passed: @Composable ColumnScope.(TestsUi) -> Unit,
    tools: @Composable RowScope.() -> Unit = {},
) {
    val frame = code.frame
    if (frame == null) {
        Box(modifier.fillMaxSize())
        return
    }
    // The text lives next to the field: a text field fed from a flow drops characters while typing.
    // It is kept above the result page, so the code is still there when the learner comes back to it.
    val editor = rememberSaveable(code.phase, code.start.serial, saver = EditorState.saver(frame.profile)) {
        EditorState(code.start.text, frame.profile)
    }
    LaunchedEffect(editor.text) { actions.onEdited(editor.text) }
    // Leaving the app within the half second after a keystroke must not lose it.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { actions.onSave() }

    val result = code.result
    if (result != null) {
        BackHandler(onBack = actions.onCloseResult)
        TestsPage(result, actions, passed, modifier)
        return
    }

    val keyboard = LocalSoftwareKeyboardController.current
    val typing = WindowInsets.isImeVisible
    var askReset by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        task(typing)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Button(
                onClick = {
                    // The result needs the room the keyboard takes.
                    keyboard?.hide()
                    actions.onRun(editor.text)
                },
                enabled = !code.running && editor.text.isNotBlank(),
            ) {
                Text(stringResource(R.string.code_run))
            }
            Text(
                if (code.running) stringResource(R.string.code_running) else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            tools()
            if (code.canReset) {
                TextButton(onClick = { askReset = true }, enabled = !code.running) {
                    Text(stringResource(R.string.code_reset))
                }
            }
        }
        HorizontalDivider()
        // The program did not fit the tests: what must change, in the lesson's words.
        code.rejectedWhy?.let { why ->
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(why, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
        CodeEditor(
            state = editor,
            profile = frame.profile,
            tokenize = actions.tokenize,
            diagnostics = code.diagnostics,
            header = frame.header,
            footer = frame.footer,
            firstLineNumber = frame.firstLineNumber,
            indent = frame.indent,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }

    if (askReset) {
        AlertDialog(
            onDismissRequest = { askReset = false },
            title = { Text(stringResource(R.string.code_reset_ask)) },
            text = { Text(stringResource(R.string.code_reset_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askReset = false
                        actions.onReset()
                    },
                ) {
                    Text(stringResource(R.string.code_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { askReset = false }) {
                    Text(stringResource(R.string.code_cancel))
                }
            },
        )
    }
}

/**
 * What a run of the tests gave: how many passed, each test, and for the first failed one what
 * is wrong, the thinking behind it when the lesson knows it, the expected output above the
 * actual one, and the way to the replay on the learner's own code.
 */
@Composable
private fun TestsPage(result: TestsUi, actions: CodeActions, passed: @Composable ColumnScope.(TestsUi) -> Unit, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            if (result.passed) stringResource(R.string.tests_all_passed)
            else stringResource(R.string.tests_summary, result.passedCount, result.tests.size),
            style = MaterialTheme.typography.titleMedium,
        )
        val testsHeight = (LocalConfiguration.current.screenHeightDp * TESTS_PART_OF_SCREEN).dp.coerceAtLeast(MIN_TESTS_HEIGHT)
        TestResultsList(result.tests, Modifier.fillMaxWidth().heightIn(max = testsHeight).verticalScroll(rememberScrollState()))
        if (result.passed) {
            passed(result)
            return@Column
        }
        HorizontalDivider()
        // What is wrong, and the two outputs at the height their lines need: the part between the test list and the buttons scrolls
        // when five or six lines do not fit, and says so. The buttons stay in view.
        val scroll = rememberScrollState()
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            result.headline?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium) }
            result.why?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            val expected = result.expected
            val actual = result.actual
            if (expected != null && actual != null) {
                CharGridCompare(
                    expected, actual, Modifier.fillMaxWidth().height(charGridCompareHeight(expected, actual)),
                    dotsDefault = LocalAppSettings.current.dotsDefault, line = result.line, column = result.column,
                )
            }
        }
        if (scroll.canScrollForward) {
            Text(
                stringResource(R.string.tests_more),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (result.canReplay) {
                Button(onClick = actions.onReplay) {
                    Text(stringResource(R.string.feedback_replay))
                }
            }
            OutlinedButton(onClick = actions.onCloseResult) {
                Text(stringResource(R.string.code_back_to_code))
            }
        }
    }
}
