package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.CodeUi
import com.javavisual.app.ui.lesson.ExampleUi
import com.javavisual.app.ui.lesson.feedback.HintSheet
import com.javavisual.app.ui.theme.CodeTextStyle

private val MAX_TASK_HEIGHT = 260.dp

/**
 * Write: the problem solved from an empty editor. In `body` mode the learner writes the
 * statements inside `main`; the wrapper and the input variables are shown dimmed and cannot
 * be edited. In `file` mode the learner writes the whole file and each test gives the input
 * variables their values. The lesson is passed when the code passes every test, and in no
 * other way. There is nothing to skip it with, and the tests can be run as often as the
 * learner likes.
 *
 * Failed runs open hints: the Hint button says how many more are needed, then opens them.
 */
@Composable
fun WritePhase(code: CodeUi, actions: CodeActions, modifier: Modifier = Modifier) {
    val hint = code.hint
    var hintOpen by rememberSaveable { mutableStateOf(false) }
    CodeWorkspace(
        code = code,
        actions = actions,
        modifier = modifier,
        task = { typing -> if (typing) TaskLine(code.task) else Task(code.task, code.example) },
        // Passing does not come back here: the lesson goes on to its Done page.
        passed = {},
        tools = {
            if (hint != null) {
                val locked = hint.runsToNext?.takeIf { !hint.open }
                OutlinedButton(onClick = { hintOpen = true }, enabled = hint.open) {
                    Text(if (locked != null) pluralStringResource(R.plurals.hint_locked, locked, locked) else stringResource(R.string.hint_button))
                }
            }
        },
    )
    if (hintOpen && hint != null && hint.open) {
        HintSheet(
            hint = hint,
            onWatch = {
                hintOpen = false
                actions.onWatchHint()
            },
            onDismiss = { hintOpen = false },
        )
    }
}

/** With the keyboard open the editor needs the room: the first line of the task stays. */
@Composable
private fun TaskLine(task: List<String>) {
    Text(
        task.firstOrNull().orEmpty(),
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** The problem statement: the prompt, and the example test with what the program must print for it. */
@Composable
private fun Task(task: List<String>, example: ExampleUi?) {
    val scroll = rememberScrollState()
    Column {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = MAX_TASK_HEIGHT)
            .verticalScroll(scroll)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        for (line in task) Text(line, style = MaterialTheme.typography.bodyLarge)
        if (example == null) return@Column
        Text(
            stringResource(R.string.write_example, example.name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (example.expected.isEmpty()) {
            Text(stringResource(R.string.write_example_prints_nothing), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Text(stringResource(R.string.write_example_prints), style = MaterialTheme.typography.bodyMedium)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(example.expected, style = CodeTextStyle, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }
    }
    // The task area is capped, so a long prompt or example scrolls: say so while there is more below.
    if (scroll.canScrollForward) {
        Text(
            stringResource(R.string.write_task_more),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        )
    }
    }
}
