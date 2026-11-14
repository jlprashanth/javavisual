package com.javavisual.app.ui.lesson

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.phase.WatchPhase
import com.javavisual.lesson.model.Phase

/**
 * One lesson: its title, the phase stepper, and the phase on screen. Phases are a state of
 * this screen, not destinations; what the learner has done is already stored when they leave.
 */
@Composable
fun LessonScreen(
    lessonId: String,
    onBack: () -> Unit,
    viewModel: LessonViewModel = viewModel(factory = LessonViewModel.factory(lessonId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // A locked lesson cannot be opened, whatever asked for it.
    LaunchedEffect(state.locked) { if (state.locked) onBack() }
    if (!state.loaded || state.locked) return

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 12.dp)) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.lesson_back))
            }
            Text(
                stringResource(R.string.learn_lesson, state.day, state.title),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        PhaseStepper(state.phases, state.shown, onSelect = viewModel::selectPhase)
        HorizontalDivider()
        val watch = state.watch
        if (watch != null) {
            WatchPhase(
                watch = watch,
                onPrevious = viewModel::previousPage,
                onNext = viewModel::nextPage,
                onSegmentEnd = viewModel::onSegmentEnd,
                onGoOn = { viewModel.selectPhase(Phase.PREDICT) },
                modifier = Modifier.weight(1f),
            )
        } else {
            // Predict, Trace, Fix and Write are built in the next milestones.
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.lesson_phase_not_built, stringResource(phaseLabel(state.shown))),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
