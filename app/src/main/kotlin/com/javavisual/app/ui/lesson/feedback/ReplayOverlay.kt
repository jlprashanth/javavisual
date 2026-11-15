package com.javavisual.app.ui.lesson.feedback

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.ReplayUi
import com.javavisual.app.ui.player.PlayerScaffold

/**
 * The run behind an explanation, open on the step where the thinking went wrong. It covers
 * the question; the learner steps both ways, closes it and tries again. Hint 3 is shown the
 * same way: a correct run with its source hidden.
 */
@Composable
fun ReplayOverlay(replay: ReplayUi, onClose: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onClose)
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp)) {
                Text(
                    replay.correctRunOf?.let { stringResource(R.string.hint_watch_title, it) } ?: replay.why ?: replay.headline,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                )
                TextButton(onClick = onClose) {
                    Text(stringResource(R.string.replay_close))
                }
            }
            HorizontalDivider()
            key(replay.player) {
                PlayerScaffold(state = replay.player, viz = replay.viz, modifier = Modifier.weight(1f), hideSource = replay.hideSource)
            }
        }
    }
}
