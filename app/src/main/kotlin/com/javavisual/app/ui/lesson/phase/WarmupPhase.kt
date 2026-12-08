package com.javavisual.app.ui.lesson.phase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.WarmupUi
import com.javavisual.app.ui.player.PlayerScaffold

/**
 * The warm-up: one question from an earlier lesson, asked once before Watch. A right answer
 * is marked right and Next goes on to Watch. A wrong one is explained and replayed like any predict answer, and then
 * the part of the earlier lesson that teaches it is played again; after that the lesson goes
 * on. There is no second try and no timer, and nothing here can hold the lesson back.
 */
@Composable
fun WarmupPhase(
    warmup: WarmupUi,
    onSubmit: (answer: String) -> Unit,
    onReviewEnd: () -> Unit,
    onGoOn: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        val review = warmup.review
        if (!warmup.reviewing) {
            Text(
                stringResource(R.string.warmup_from, warmup.sourceDay),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
            HorizontalDivider()
            PredictQuestion(
                itemId = warmup.itemId,
                prompt = warmup.prompt,
                code = warmup.code,
                input = warmup.input,
                options = warmup.options,
                // One answer: after it the question only waits for the explanation to be closed.
                enabled = !warmup.answered,
                onSubmit = onSubmit,
                solved = warmup.solved,
                onNext = onNext,
            )
            return@Column
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.warmup_review, warmup.reviewTitle),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.warmup_review_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onGoOn, enabled = warmup.reviewEnded) {
                Text(stringResource(R.string.lesson_go_on, stringResource(R.string.phase_watch)))
            }
        }
        HorizontalDivider()
        if (review != null) {
            key(review.player) {
                PlayerScaffold(
                    state = review.player,
                    viz = review.viz,
                    modifier = Modifier.weight(1f),
                    notes = review.notes,
                    onReachedEnd = onReviewEnd,
                )
            }
        }
    }
}
