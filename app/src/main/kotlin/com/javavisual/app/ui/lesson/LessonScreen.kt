package com.javavisual.app.ui.lesson

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.feedback.FeedbackSheet
import com.javavisual.app.ui.lesson.feedback.ReplayOverlay
import com.javavisual.app.ui.lesson.phase.CodeActions
import com.javavisual.app.ui.lesson.phase.DonePhase
import com.javavisual.app.ui.lesson.phase.FixPhase
import com.javavisual.app.ui.lesson.phase.PredictPhase
import com.javavisual.app.ui.lesson.phase.TracePhase
import com.javavisual.app.ui.lesson.phase.WarmupPhase
import com.javavisual.app.ui.lesson.phase.WatchPhase
import com.javavisual.app.ui.lesson.phase.WritePhase
import com.javavisual.lesson.model.Phase

/**
 * One lesson: its title, the phase stepper, and the phase on screen. Phases are a state of
 * this screen, not destinations; what the learner has done is already stored when they leave.
 */
@Composable
fun LessonScreen(
    lessonId: String,
    onBack: () -> Unit,
    onOpenLesson: (lessonId: String) -> Unit,
    viewModel: LessonViewModel = viewModel(factory = LessonViewModel.factory(lessonId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // A locked lesson cannot be opened, whatever asked for it.
    LaunchedEffect(state.locked) { if (state.locked) onBack() }
    if (!state.loaded || state.locked) return

    Box(Modifier.fillMaxSize().imePadding()) {
        LessonBody(state, viewModel, onBack, onOpenLesson)
        // The replay covers the question, which stays as the learner left it underneath.
        state.replay?.let { ReplayOverlay(it, onClose = viewModel::closeReplay) }
    }
    state.feedback?.let { FeedbackSheet(it, onReplay = viewModel::openReplay, onDismiss = viewModel::dismissFeedback) }
}

@Composable
private fun LessonBody(state: LessonUiState, viewModel: LessonViewModel, onBack: () -> Unit, onOpenLesson: (String) -> Unit) {
    val codeActions = remember(viewModel) {
        CodeActions(
            tokenize = viewModel::tokenize,
            onEdited = viewModel::onCodeEdited,
            onRun = viewModel::runCode,
            onReset = viewModel::resetCode,
            onSave = viewModel::saveDrafts,
            onReplay = viewModel::openReplay,
            onCloseResult = viewModel::closeResult,
            onWatchHint = viewModel::openHintRun,
        )
    }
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
        val predict = state.predict
        val trace = state.trace
        val code = state.code
        val done = state.done
        val warmup = state.warmup
        if (warmup != null) {
            WarmupPhase(
                warmup = warmup,
                onSubmit = viewModel::submitWarmup,
                onReviewEnd = viewModel::onWarmupReviewEnd,
                onGoOn = viewModel::finishWarmup,
                onNext = viewModel::nextAfterWarmup,
                modifier = Modifier.weight(1f),
            )
        } else if (watch != null) {
            WatchPhase(
                watch = watch,
                onPrevious = viewModel::previousPage,
                onNext = viewModel::nextPage,
                onSegmentEnd = viewModel::onSegmentEnd,
                onGoOn = { viewModel.selectPhase(Phase.PREDICT) },
                modifier = Modifier.weight(1f),
            )
        } else if (predict != null) {
            PredictPhase(
                predict = predict,
                onPrevious = viewModel::previousPage,
                onNext = viewModel::nextPage,
                onSubmit = viewModel::submitPredict,
                onNextQuestion = viewModel::nextQuestion,
                onGoOn = { viewModel.selectPhase(Phase.TRACE) },
                modifier = Modifier.weight(1f),
            )
        } else if (trace != null) {
            TracePhase(
                trace = trace,
                onPrevious = viewModel::previousPage,
                onNext = viewModel::nextPage,
                onSubmit = viewModel::submitTrace,
                onGoOn = { viewModel.selectPhase(Phase.FIX) },
                modifier = Modifier.weight(1f),
            )
        } else if (code != null && code.phase == Phase.FIX) {
            FixPhase(code, codeActions, onGoOn = { viewModel.selectPhase(Phase.WRITE) }, modifier = Modifier.weight(1f))
        } else if (code != null) {
            WritePhase(code, codeActions, modifier = Modifier.weight(1f))
        } else if (done != null) {
            DonePhase(done, onOpenLesson = onOpenLesson, onBack = onBack, modifier = Modifier.weight(1f))
        } else {
            Box(Modifier.weight(1f).fillMaxWidth())
        }
    }
}
