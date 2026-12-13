package com.javavisual.app.ui.learn

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.ui.LanguageSwitcher

/**
 * The course: "Continue" on top, then one card per stage that opens to its lessons,
 * `Day 24 · A loop inside a loop`, each with its state. A locked lesson does not open.
 */
@Composable
fun LearnScreen(
    onOpenLesson: (lessonId: String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: LearnViewModel = viewModel(factory = LearnViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The stage cards the learner opened or closed by hand. Null: only the stage to continue in is open.
    var chosen by rememberSaveable(state.language.id) { mutableStateOf<List<String>?>(null) }
    val open = chosen ?: listOfNotNull(state.continueStage)

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenSettings) {
                Text(stringResource(R.string.settings_title))
            }
        }
        LanguageSwitcher(state.languages, state.language, onSelect = viewModel::chooseLanguage)
        Lessons(state, open, onToggle = { id -> chosen = if (id in open) open - id else open + id }, onOpenLesson = onOpenLesson)
    }
}

@Composable
private fun Lessons(state: LearnUiState, open: List<String>, onToggle: (stageId: String) -> Unit, onOpenLesson: (String) -> Unit) {
    when {
        !state.loaded -> Unit
        state.stages.all { it.lessons.isEmpty() } -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.learn_empty))
        }
        else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
            state.continueLesson?.let { next ->
                item(key = "continue") { ContinueCard(next, onClick = { onOpenLesson(next.id) }) }
            }
            items(state.stages, key = { it.id }) { stage ->
                StageCard(
                    stage = stage,
                    expanded = stage.id in open,
                    onToggle = { onToggle(stage.id) },
                    onOpenLesson = onOpenLesson,
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(lesson: LessonRow, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.learn_continue), style = MaterialTheme.typography.labelLarge)
            Text(
                stringResource(R.string.learn_lesson, lesson.day, lesson.title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun StageCard(stage: StageRow, expanded: Boolean, onToggle: () -> Unit, onOpenLesson: (String) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.learn_stage, stage.number, stage.title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.learn_stage_passed, stage.lessons.count { it.state == LessonState.PASSED }, stage.lessons.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(if (expanded) R.string.learn_stage_close else R.string.learn_stage_open),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (expanded) {
            for (lesson in stage.lessons) {
                HorizontalDivider()
                LessonLine(lesson, onClick = { onOpenLesson(lesson.id) })
            }
        }
    }
}

@Composable
private fun LessonLine(lesson: LessonRow, onClick: () -> Unit) {
    val locked = !lesson.opens
    val color = if (locked) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            // A locked lesson is not clickable at all: there is nothing a tap could open.
            .then(if (locked) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        StateIcon(lesson.state, color)
        Text(
            stringResource(R.string.learn_lesson, lesson.day, lesson.title),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (lesson.state == LessonState.IN_PROGRESS) FontWeight.Bold else FontWeight.Normal,
            color = color,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

/** Lock, open circle, half circle or check. Drawn here: the app has no icon library. */
@Composable
private fun StateIcon(state: LessonState, color: Color) {
    val description = stringResource(
        when (state) {
            LessonState.LOCKED -> R.string.learn_state_locked
            LessonState.AVAILABLE -> R.string.learn_state_available
            LessonState.IN_PROGRESS -> R.string.learn_state_in_progress
            LessonState.PASSED -> R.string.learn_state_passed
        },
    )
    val passedColor = MaterialTheme.colorScheme.primary
    val onPassed = MaterialTheme.colorScheme.onPrimary
    Canvas(
        Modifier
            .size(22.dp)
            .semantics { contentDescription = description },
    ) {
        val line = size.minDimension / 10f
        val stroke = Stroke(width = line, cap = StrokeCap.Round)
        val radius = size.minDimension / 2f - line
        when (state) {
            LessonState.LOCKED -> {
                // The shackle, then the body in front of its lower half.
                val shackle = size.width * 0.44f
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset((size.width - shackle) / 2f, size.height * 0.1f),
                    size = Size(shackle, shackle),
                    style = stroke,
                )
                drawLine(color, Offset((size.width - shackle) / 2f, size.height * 0.32f), Offset((size.width - shackle) / 2f, size.height * 0.5f), line, StrokeCap.Round)
                drawLine(color, Offset((size.width + shackle) / 2f, size.height * 0.32f), Offset((size.width + shackle) / 2f, size.height * 0.5f), line, StrokeCap.Round)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(size.width * 0.16f, size.height * 0.46f),
                    size = Size(size.width * 0.68f, size.height * 0.46f),
                    cornerRadius = CornerRadius(line * 1.5f),
                )
            }
            LessonState.AVAILABLE -> drawCircle(color, radius, style = stroke)
            LessonState.IN_PROGRESS -> {
                drawCircle(color, radius, style = stroke)
                drawArc(
                    color = color,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                )
            }
            LessonState.PASSED -> {
                drawCircle(passedColor, radius + line / 2f)
                val tick = Stroke(width = line * 1.4f, cap = StrokeCap.Round)
                drawLine(onPassed, Offset(size.width * 0.30f, size.height * 0.52f), Offset(size.width * 0.44f, size.height * 0.66f), tick.width, StrokeCap.Round)
                drawLine(onPassed,Offset(size.width * 0.44f, size.height * 0.66f), Offset(size.width * 0.70f, size.height * 0.36f), tick.width, StrokeCap.Round)
            }
        }
    }
}
