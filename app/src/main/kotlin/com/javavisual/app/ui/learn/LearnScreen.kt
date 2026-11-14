package com.javavisual.app.ui.learn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R

/** The lessons of the course, one line each: `Day 24 · A loop inside a loop`. They cannot be opened yet. */
@Composable
fun LearnScreen(viewModel: LearnViewModel = viewModel(factory = LearnViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when {
        !state.loaded -> Unit
        state.lessons.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.learn_empty))
        }
        else -> LazyColumn(Modifier.fillMaxSize()) {
            items(state.lessons, key = { it.id }) { lesson ->
                Text(
                    stringResource(R.string.learn_lesson, lesson.day, lesson.title),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                )
                HorizontalDivider()
            }
        }
    }
}
