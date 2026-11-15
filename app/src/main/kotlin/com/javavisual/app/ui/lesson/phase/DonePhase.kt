package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.DoneUi

/**
 * A passed lesson: one plain line, and the way on. No points and no celebration. Every phase
 * of the lesson can still be opened from the stepper above.
 */
@Composable
fun DonePhase(done: DoneUi, onOpenLesson: (lessonId: String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier.fillMaxSize().padding(16.dp)) {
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
}
