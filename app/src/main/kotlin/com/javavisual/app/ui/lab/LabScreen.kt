package com.javavisual.app.ui.lab

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.javavisual.app.R
import com.javavisual.app.ui.lesson.feedback.DiagnosticsList
import com.javavisual.app.ui.theme.CodeTextStyle

/** The free sandbox. For now: a plain text field, a Check button and the list of problems. */
@Composable
fun LabScreen(viewModel: LabViewModel = viewModel(factory = LabViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The text lives next to the field: a text field fed from a flow drops characters while typing.
    var source by rememberSaveable { mutableStateOf(viewModel.starterFile) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        OutlinedTextField(
            value = source,
            onValueChange = {
                if (it != source) {
                    source = it
                    viewModel.onEdited()
                }
            },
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
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = { viewModel.check(source) }) {
                Text(stringResource(R.string.lab_check))
            }
            if (state.checked && state.diagnostics.isEmpty()) {
                Spacer(Modifier.width(12.dp))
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
