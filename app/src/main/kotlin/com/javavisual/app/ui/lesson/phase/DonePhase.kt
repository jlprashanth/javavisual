package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.CodeView
import com.javavisual.app.ui.lesson.DoneUi

/**
 * A passed lesson: one plain line, the way on, and the learner's own code with the lesson's
 * solution under it. This is the only place the solution is shown, and only now. No points
 * and no celebration. Every phase of the lesson can still be opened from the stepper above.
 */
@Composable
fun DonePhase(done: DoneUi, onOpenLesson: (lessonId: String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(stringResource(R.string.done_passed), style = MaterialTheme.typography.headlineSmall)
            val next = done.next
            if (next != null) {
                Button(onClick = { onOpenLesson(next.id) }) {
                    Text(stringResource(R.string.done_next, stringResource(R.string.learn_lesson, next.day, next.title)))
                }
            } else {
                // The last lesson of the course.
                Button(onClick = onBack) {
                    Text(stringResource(R.string.done_back))
                }
            }
        }
        // One above the other: a phone is too narrow for two programs side by side.
        done.yours?.let { Program(stringResource(R.string.done_your_code), it, Modifier.weight(1f)) }
        done.solution?.let { Program(stringResource(R.string.done_solution), it, Modifier.weight(1f)) }
    }
}

@Composable
private fun Program(title: String, code: CodeView, modifier: Modifier) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider()
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
        StaticCode(code, Modifier.fillMaxWidth().weight(1f))
    }
}
