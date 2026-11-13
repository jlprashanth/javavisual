package com.javavisual.app.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.LanguageId
import com.javavisual.trace.LanguageRuntime
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.Token
import com.javavisual.trace.viz.VizAutoSelect
import com.javavisual.trace.viz.VizSpec
import kotlinx.coroutines.CoroutineDispatcher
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
    /** A run has been asked for and is not finished. */
    val running: Boolean = false,
    /** Not null: the program ran and the player is showing it. The editor and the player are two states of one screen. */
    val player: PlayerState? = null,
    /** The visualizers picked for the trace the player shows. */
    val viz: List<VizSpec> = emptyList(),
)

class LabViewModel(
    private val runtime: LanguageRuntime,
    /** Every `check` and `run` goes through this one thread. */
    private val interpreter: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(LabUiState())
    val state: StateFlow<LabUiState> = _state.asStateFlow()

    /** Symbol keys, indentation and the text of a new snippet. */
    val editorProfile: EditorProfile get() = runtime.editorProfile

    /** Colors for the editor. Fast enough for every keystroke. */
    fun tokenize(source: String): List<Token> = runtime.tokenize(source)

    /** Counts edits, so a result that arrives after the text changed is dropped. */
    private var edits = 0

    /** The text the last result was about. */
    private var lastText = runtime.editorProfile.starterFile

    /**
     * The editor shows [text]. When that is a different text, the last result no longer
     * describes it. Showing the same text again (coming back to the Lab tab) changes nothing.
     */
    fun onEdited(text: String) {
        if (text == lastText) return
        lastText = text
        edits++
        _state.update { LabUiState() }
    }

    fun check(source: String) {
        val startedAt = edits
        viewModelScope.launch {
            val diagnostics = withContext(interpreter) { runtime.check(source) }
            if (edits == startedAt) _state.update { LabUiState(checked = true, diagnostics = diagnostics) }
        }
    }

    /** Runs the program. Problems are listed like after Check; a program that ran opens the player at step 0. */
    fun run(source: String) {
        if (_state.value.running) return
        val startedAt = edits
        _state.update { it.copy(running = true) }
        viewModelScope.launch {
            val (result, viz) = withContext(interpreter) {
                val result = runtime.run(RunRequest(source))
                // No lesson says which views fit a snippet, so they are picked from the trace.
                result to if (result is RunResult.Ran) VizAutoSelect.select(result.trace) else emptyList()
            }
            if (edits != startedAt) return@launch
            _state.update {
                when (result) {
                    is RunResult.Rejected -> LabUiState(checked = true, diagnostics = result.diagnostics)
                    is RunResult.Ran -> LabUiState(checked = true, player = PlayerState(result.trace), viz = viz)
                }
            }
        }
    }

    /** Back to the editor. */
    fun closePlayer() {
        _state.update { it.copy(player = null, viz = emptyList()) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as JavaVisualApp
                LabViewModel(app.runtimes.get(LanguageId.JAVA), app.interpreterDispatcher)
            }
        }
    }
}
