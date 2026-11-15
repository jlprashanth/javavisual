package com.javavisual.app.ui.lesson.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.HintUi

/**
 * The hints of the Write phase that failed runs have opened: the approach, then the steps in
 * plain words, then the way to a correct run with its source hidden. The solution's code is
 * never here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HintSheet(hint: HintUi, onWatch: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            for ((index, text) in hint.texts.withIndex()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.hint_number, index + 1),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(text, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (hint.canWatch) {
                Text(
                    stringResource(R.string.hint_watch_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            hint.runsToNext?.let { runs ->
                Text(
                    pluralStringResource(R.plurals.hint_next, runs, runs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hint.canWatch) {
                    Button(onClick = onWatch) {
                        Text(stringResource(R.string.hint_watch))
                    }
                }
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.hint_close))
                }
            }
        }
    }
}
