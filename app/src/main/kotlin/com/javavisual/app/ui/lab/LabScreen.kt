package com.javavisual.app.ui.lab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R
import com.javavisual.app.ui.editor.CodeEditor
import com.javavisual.app.ui.editor.EditorState
import com.javavisual.app.ui.player.PlayerScaffold
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.Token
import com.javavisual.trace.viz.VizSpec

/**
 * The free sandbox. Two states of one screen: the editor with Check and Run, and the player
 * showing the program that ran.
 */
@Composable
fun LabScreen(viewModel: LabViewModel = viewModel(factory = LabViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile = viewModel.editorProfile
    // The text lives next to the field: a text field fed from a flow drops characters while typing.
    val editor = rememberSaveable(saver = EditorState.saver(profile)) {
        EditorState(profile.starterFile, profile, cursor = startCursor(profile.starterFile))
    }
    val tokenize = remember(viewModel) { viewModel::tokenize }
    LaunchedEffect(editor.text) { viewModel.onEdited(editor.text) }

    val player = state.player
    if (player != null) {
        BackHandler { viewModel.closePlayer() }
        LabPlayer(player, state.viz, onEdit = viewModel::closePlayer)
    } else {
        LabEditor(
            editor = editor,
            profile = profile,
            tokenize = tokenize,
            state = state,
            onCheck = { viewModel.check(editor.text) },
            onRun = { viewModel.run(editor.text) },
        )
    }
}

/** Where typing starts in a new snippet: at the end of its first blank line, the body of `main`. */
internal fun startCursor(starter: String): Int {
    var lineStart = 0
    while (lineStart < starter.length) {
        val lineEnd = starter.indexOf('\n', lineStart).let { if (it < 0) starter.length else it }
        if (lineEnd > lineStart && starter.substring(lineStart, lineEnd).isBlank()) return lineEnd
        lineStart = lineEnd + 1
    }
    return starter.length
}

@Composable
private fun LabPlayer(player: PlayerState, viz: List<VizSpec>, onEdit: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TextButton(onClick = onEdit, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(stringResource(R.string.lab_edit))
        }
        PlayerScaffold(player, viz = viz, modifier = Modifier.weight(1f))
    }
}

/**
 * Check and Run on top, where the keyboard never covers them; then the editor, whose symbol
 * row ends directly above the keyboard.
 */
@Composable
private fun LabEditor(
    editor: EditorState,
    profile: EditorProfile,
    tokenize: (String) -> List<Token>,
    state: LabUiState,
    onCheck: () -> Unit,
    onRun: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onCheck) {
                Text(stringResource(R.string.lab_check))
            }
            Button(
                onClick = {
                    // The player needs the room the keyboard takes.
                    keyboard?.hide()
                    onRun()
                },
                enabled = !state.running,
            ) {
                Text(stringResource(R.string.lab_run))
            }
            if (state.checked && state.diagnostics.isEmpty()) {
                Text(stringResource(R.string.lab_no_problems), style = MaterialTheme.typography.bodyLarge)
            }
        }
        HorizontalDivider()
        // The whole file is the learner's: no fixed lines around it, numbers from 1, no shift.
        CodeEditor(
            state = editor,
            profile = profile,
            tokenize = tokenize,
            diagnostics = state.diagnostics,
            header = "",
            footer = "",
            firstLineNumber = 1,
            indent = 0,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}
