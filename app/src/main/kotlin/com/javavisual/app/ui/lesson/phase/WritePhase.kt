package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.CodeUi
import com.javavisual.app.ui.lesson.ExampleUi
import com.javavisual.app.ui.theme.CodeTextStyle

private val MAX_TASK_HEIGHT = 260.dp

/**
 * Write: the problem solved from an empty editor (`body` mode: the statements inside `main`;
 * the wrapper and the input variables are shown dimmed and cannot be edited). The lesson is
 * passed when the code passes every test, and in no other way. There is nothing to skip it
 * with, and the tests can be run as often as the learner likes.
 */
@Composable
fun WritePhase(code: CodeUi, actions: CodeActions, modifier: Modifier = Modifier) {
    CodeWorkspace(
        code = code,
        actions = actions,
        modifier = modifier,
        task = { typing -> if (typing) TaskLine(code.task) else Task(code.task, code.example) },
        // Passing does not come back here: the lesson goes on to its Done page.
        passed = {},
    )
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
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = MAX_TASK_HEIGHT)
            .verticalScroll(rememberScrollState())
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
}
