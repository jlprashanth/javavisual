package com.javavisual.app.ui.lab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.feedback.DiagnosticsList
import com.javavisual.app.ui.player.PlayerScaffold
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.app.ui.theme.CodeTextStyle
import com.javavisual.trace.viz.VizSpec

/**
 * The free sandbox. Two states of one screen: the editor (for now a plain text field) with
 * Check and Run, and the player showing the program that ran.
 */
@Composable
fun LabScreen(viewModel: LabViewModel = viewModel(factory = LabViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The text lives next to the field: a text field fed from a flow drops characters while typing.
    var source by rememberSaveable { mutableStateOf(viewModel.starterFile) }

    val player = state.player
    if (player != null) {
        BackHandler { viewModel.closePlayer() }
        LabPlayer(player, state.viz, onEdit = viewModel::closePlayer)
    } else {
        LabEditor(
            source = source,
            state = state,
            onSourceChange = {
                if (it != source) {
                    source = it
                    viewModel.onEdited()
                }
            },
            onCheck = { viewModel.check(source) },
            onRun = { viewModel.run(source) },
        )
    }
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

@Composable
private fun LabEditor(
    source: String,
    state: LabUiState,
    onSourceChange: (String) -> Unit,
    onCheck: () -> Unit,
    onRun: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        OutlinedTextField(
            value = source,
            onValueChange = onSourceChange,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
            ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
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
        if (state.diagnostics.isNotEmpty()) {
            DiagnosticsList(
                diagnostics = state.diagnostics,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
            )
        }
    }
}
