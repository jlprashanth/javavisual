package com.javavisual.app.ui.lesson.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.FeedbackUi

/**
 * What the learner is told after a wrong answer: what is wrong, the thinking behind it when
 * the lesson knows it, and the way to the replay. The right answer is never part of it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackSheet(feedback: FeedbackUi, onReplay: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text(feedback.headline, style = MaterialTheme.typography.titleMedium)
            if (feedback.why != null) Text(feedback.why, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (feedback.canReplay) {
                    Button(onClick = onReplay) {
                        Text(stringResource(R.string.feedback_replay))
                    }
                }
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(if (feedback.retry) R.string.feedback_try_again else R.string.feedback_go_on))
                }
            }
        }
    }
}
