package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.WatchUi
import com.javavisual.app.ui.player.PlayerScaffold

/**
 * Watch: the lesson's programs, run and stepped through one segment at a time. A segment is
 * done when its last step has been shown once; then the next one opens. After the last
 * segment come the takeaways.
 */
@Composable
fun WatchPhase(
    watch: WatchUi,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSegmentEnd: (segmentId: String) -> Unit,
    onGoOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (watch.onTakeaways) stringResource(R.string.watch_takeaways)
                    else stringResource(R.string.watch_part, watch.page + 1, watch.segmentCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!watch.onTakeaways) {
                    Text(watch.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(onClick = onPrevious, enabled = watch.page > 0) {
                Text(stringResource(R.string.watch_previous))
            }
            if (!watch.onTakeaways) {
                Button(onClick = onNext, enabled = watch.canGoNext) {
                    Text(stringResource(if (watch.page == watch.segmentCount - 1) R.string.watch_takeaways else R.string.watch_next))
                }
            }
        }
        HorizontalDivider()
        val run = watch.run
        when {
            watch.onTakeaways -> Takeaways(watch.takeaways, watch.complete, onGoOn, Modifier.weight(1f))
            run != null -> key(run.player) {
                PlayerScaffold(
                    state = run.player,
                    viz = run.viz,
                    modifier = Modifier.weight(1f),
                    notes = run.notes,
                    onReachedEnd = { onSegmentEnd(run.segmentId) },
                )
            }
        }
    }
}

@Composable
private fun Takeaways(takeaways: List<String>, complete: Boolean, onGoOn: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        for (takeaway in takeaways) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(takeaway, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
            }
        }
        if (complete) {
            Text(stringResource(R.string.watch_complete), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(onClick = onGoOn) {
            Text(stringResource(R.string.watch_go_on))
        }
    }
}
