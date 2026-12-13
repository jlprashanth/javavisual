package com.javavisual.app.ui.lab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.R
import com.javavisual.app.ui.LanguageSwitcher
import com.javavisual.app.ui.editor.CodeEditor
import com.javavisual.app.ui.editor.EditorState
import com.javavisual.app.ui.player.PlayerScaffold
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.LanguageId
import com.javavisual.trace.Token
import com.javavisual.trace.viz.VizSpec
import kotlinx.coroutines.launch

/**
 * The free sandbox. States of one screen: the editor with Check and Run, the player showing
 * the program that ran, and the list of saved snippets.
 */
@Composable
fun LabScreen() {
    val container = (LocalContext.current.applicationContext as JavaVisualApp).container
    val chosen by container.settings.lastLanguage.collectAsStateWithLifecycle(LanguageId.JAVA)
    val languages = container.languages
    val language = chosen.takeIf { it in languages } ?: LanguageId.JAVA
    val scope = rememberCoroutineScope()
    // Each language has its own Lab: its own editor, snippets and symbol row.
    key(language) {
        LabContent(
            viewModel = viewModel(key = "lab-${language.id}", factory = LabViewModel.factory(language)),
            languageBar = { LanguageSwitcher(languages, language, onSelect = { scope.launch { container.settings.setLastLanguage(it) } }) },
        )
    }
}

@Composable
private fun LabContent(viewModel: LabViewModel, languageBar: @Composable () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    // Nothing to type into before the snippet to open has been read.
    if (!state.loaded) return
    val profile = viewModel.editorProfile
    // The text lives next to the field: a text field fed from a flow drops characters while typing.
    // Another snippet in the editor is another editor: its own text, cursor and undo history.
    val editor = rememberSaveable(state.open.serial, saver = EditorState.saver(profile)) {
        EditorState(state.open.text, profile, cursor = startCursor(state.open.text))
    }
    val tokenize = remember(viewModel) { viewModel::tokenize }
    LaunchedEffect(editor.text) { viewModel.onEdited(editor.text) }
    // Leaving the app within the half second after a keystroke must not lose it.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }

    val player = state.player
    when {
        player != null -> {
            BackHandler { viewModel.closePlayer() }
            LabPlayer(player, state.viz, onEdit = viewModel::closePlayer)
        }
        state.listing -> {
            BackHandler { viewModel.hideSnippets() }
            SnippetList(
                snippets = state.snippets,
                onOpen = viewModel::openSnippet,
                onNew = viewModel::newSnippet,
                onDelete = viewModel::deleteSnippet,
                onClose = viewModel::hideSnippets,
            )
        }
        else -> LabEditor(
            editor = editor,
            profile = profile,
            tokenize = tokenize,
            state = state,
            languageBar = languageBar,
            onCheck = { viewModel.check(editor.text) },
            onRun = { viewModel.run(editor.text) },
            onSnippets = {
                keyboard?.hide()
                viewModel.showSnippets()
            },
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
    languageBar: @Composable () -> Unit,
    onCheck: () -> Unit,
    onRun: () -> Unit,
    onSnippets: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        languageBar()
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
                Text(stringResource(R.string.lab_no_problems), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            } else {
                Box(Modifier.weight(1f))
            }
            TextButton(onClick = onSnippets) {
                Text(stringResource(R.string.lab_snippets))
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
