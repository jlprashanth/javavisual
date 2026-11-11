package com.javavisual.app.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LanguageRuntime
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LabUiState(
    /** True when [diagnostics] is the result of checking the text now in the editor. */
    val checked: Boolean = false,
    val diagnostics: List<Diagnostic> = emptyList(),
)

class LabViewModel(
    private val runtime: LanguageRuntime,
    private val checkDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val _state = MutableStateFlow(LabUiState())
    val state: StateFlow<LabUiState> = _state.asStateFlow()

    /** What a new snippet contains. */
    val starterFile: String get() = runtime.editorProfile.starterFile

    /** Counts edits, so a check that finishes after the text changed is dropped. */
    private var edits = 0

    /** The text changed: the last result no longer describes it. */
    fun onEdited() {
        edits++
        _state.update { LabUiState() }
    }

    fun check(source: String) {
        val startedAt = edits
        viewModelScope.launch {
            val diagnostics = withContext(checkDispatcher) { runtime.check(source) }
            if (edits == startedAt) _state.update { LabUiState(checked = true, diagnostics = diagnostics) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as JavaVisualApp
                LabViewModel(app.runtimes.get(LanguageId.JAVA))
            }
        }
    }
}
