package com.javavisual.app.ui.lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.R
import com.javavisual.app.data.db.LabSnippetEntity
import com.javavisual.app.data.repo.LabRepository
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.app.ui.player.playerState
import com.javavisual.app.ui.screenScope
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunOptions
import com.javavisual.trace.RunRequest
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.Token
import com.javavisual.trace.viz.VizAutoSelect
import com.javavisual.trace.viz.VizSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The text the editor starts from. A new [serial] means: forget the editor, start from [text]. */
data class OpenSnippet(val serial: Int, val text: String)

/** One saved snippet as the list shows it. */
data class SnippetRow(
    val id: Long,
    val title: String,
    /** Its first line that is not part of an empty program. */
    val preview: String,
    /** It is the one in the editor. */
    val open: Boolean,
)

data class LabUiState(
    /** False until the snippet to open has been read. */
    val loaded: Boolean = false,
    val open: OpenSnippet = OpenSnippet(0, ""),
    /** The list of snippets is on screen instead of the editor. */
    val listing: Boolean = false,
    val snippets: List<SnippetRow> = emptyList(),
    /** True when [diagnostics] is the result of checking the text now in the editor. */
    val checked: Boolean = false,
    val diagnostics: List<Diagnostic> = emptyList(),
    /** A run has been asked for and is not finished. */
    val running: Boolean = false,
    /** Not null: the program ran and the player is showing it. The editor and the player are two states of one screen. */
    val player: PlayerState? = null,
    /** The visualizers picked for the trace the player shows. */
    val viz: List<VizSpec> = emptyList(),
) {
    /** The same screen with nothing left of the last check or run. */
    fun withoutResult(): LabUiState = copy(checked = false, diagnostics = emptyList(), running = false, player = null, viz = emptyList())
}

/**
 * The Lab: one snippet in the editor, checked and run on request, and saved by itself a
 * moment after the last keystroke. The snippet changed last is the one that opens.
 */
class LabViewModel(
    private val registry: RuntimeRegistry,
    private val language: LanguageId,
    /** Every `check` and `run` goes through this one thread. */
    private val interpreter: CoroutineDispatcher,
    private val lab: LabRepository,
    /** Saves run here, so one that has started finishes although the screen is gone. */
    private val saveScope: CoroutineScope,
    /** The name of a new snippet, from its id. */
    private val snippetTitle: (id: Long) -> String,
    scope: CoroutineScope = screenScope(),
) : ViewModel(scope) {
    private val runtime = registry.get(language)
    private val starter = runtime.editorProfile.starterFile

    private val _state = MutableStateFlow(LabUiState(open = OpenSnippet(0, starter)))
    val state: StateFlow<LabUiState> = _state.asStateFlow()

    /** Symbol keys, indentation and the text of a new snippet. */
    val editorProfile: EditorProfile get() = runtime.editorProfile

    /** Colors for the editor. Fast enough for every keystroke. */
    fun tokenize(source: String): List<Token> = runtime.tokenize(source)

    /** Counts edits, so a result that arrives after the text changed is dropped. */
    private var edits = 0

    /** The text in the editor. */
    private var lastText = starter

    /** The snippet in the editor. Null: a new one that has no row yet. */
    private var openId: Long? = null

    /** The text of the open snippet as it is stored. A new snippet is stored once it differs from an empty program. */
    private var savedText = starter
    private var stored: List<LabSnippetEntity> = emptyList()
    private var pendingSave: Job? = null
    private val saving = Mutex()

    init {
        viewModelScope.launch {
            lab.newest()?.takeIf { it.language == language.id }?.let { newest ->
                openId = newest.id
                lastText = newest.code
                savedText = newest.code
            }
            _state.update { it.copy(loaded = true, open = OpenSnippet(0, lastText)) }
            lab.list(language).collect { rows ->
                stored = rows
                publishSnippets()
            }
        }
    }

    /**
     * The editor shows [text]. When that is a different text, the last result no longer
     * describes it, and the text is saved half a second after the last change. Showing the
     * same text again (coming back to the Lab tab) changes nothing.
     */
    fun onEdited(text: String) {
        if (text == lastText) return
        lastText = text
        edits++
        _state.update { it.withoutResult() }
        pendingSave?.cancel()
        pendingSave = viewModelScope.launch {
            delay(SAVE_DELAY_MILLIS)
            saveNow()
        }
    }

    /** Stores the text in the editor now, if it is not stored yet. Also called when the app goes to the background. */
    fun saveNow() {
        pendingSave?.cancel()
        pendingSave = null
        val text = lastText
        if (text == savedText) return
        saveScope.launch {
            saving.withLock {
                // Something else was opened while this waited: the text belongs to nothing now.
                if (text != lastText) return@withLock
                openId = lab.save(openId, language, text, snippetTitle)
                savedText = text
            }
            publishSnippets()
        }
    }

    fun check(source: String) {
        val startedAt = edits
        viewModelScope.launch {
            val diagnostics = withContext(interpreter) { runtime.check(source) }
            if (edits == startedAt) _state.update { it.withoutResult().copy(checked = true, diagnostics = diagnostics) }
        }
    }

    /** Runs the program. Problems are listed like after Check; a program that ran opens the player at step 0. */
    fun run(source: String) {
        if (_state.value.running) return
        val startedAt = edits
        _state.update { it.copy(running = true) }
        viewModelScope.launch {
            val ran = withContext(interpreter) {
                // A hash table walks through hash, bucket and compare as steps of their own, so the Buckets view can show each stage.
                when (val result = runtime.run(RunRequest(source, options = RunOptions(hashSteps = true)))) {
                    is RunResult.Rejected -> Ran(result.diagnostics, null, emptyList())
                    // No lesson says which views fit a snippet, so they are picked from the trace.
                    // The whole file is the learner's: no assembled program, so nothing is dimmed.
                    is RunResult.Ran -> Ran(emptyList(), playerState(result.trace, registry), VizAutoSelect.select(result.trace))
                }
            }
            if (edits != startedAt) return@launch
            _state.update { it.withoutResult().copy(checked = true, diagnostics = ran.diagnostics, player = ran.player, viz = ran.viz) }
        }
    }

    private class Ran(val diagnostics: List<Diagnostic>, val player: PlayerState?, val viz: List<VizSpec>)

    /** Back to the editor. */
    fun closePlayer() {
        _state.update { it.copy(player = null, viz = emptyList()) }
    }

    // ---- Snippets ----

    fun showSnippets() {
        saveNow()
        _state.update { it.copy(listing = true) }
    }

    fun hideSnippets() {
        _state.update { it.copy(listing = false) }
    }

    /** An empty program in the editor. It is stored when something is written in it. */
    fun newSnippet() {
        saveNow()
        saveScope.launch {
            saving.withLock { show(null, starter) }
        }
    }

    fun openSnippet(id: Long) {
        saveNow()
        saveScope.launch {
            saving.withLock {
                val snippet = lab.load(id) ?: return@withLock
                show(snippet.id, snippet.code)
            }
        }
    }

    /** Deleting the snippet in the editor leaves an empty program there. */
    fun deleteSnippet(id: Long) {
        pendingSave?.cancel()
        pendingSave = null
        saveScope.launch {
            saving.withLock {
                lab.delete(id)
                if (id == openId) show(null, starter, listing = true)
            }
        }
    }

    /** Puts another snippet in the editor. Called with [saving] held, so no save of the old one is under way. */
    private fun show(id: Long?, text: String, listing: Boolean = false) {
        openId = id
        lastText = text
        savedText = text
        edits++
        _state.update { it.withoutResult().copy(open = OpenSnippet(it.open.serial + 1, text), listing = listing) }
        publishSnippets()
    }

    private fun publishSnippets() {
        val open = openId
        val rows = stored.map { SnippetRow(it.id, it.title, preview(it.code, starter), it.id == open) }
        _state.update { it.copy(snippets = rows) }
    }

    companion object {
        /** A pause this long after the last keystroke saves the text (ARCHITECTURE section 12, Drafts). */
        const val SAVE_DELAY_MILLIS = 500L

        /** The first line of [code] that an empty program ([starter]) does not have, without its indentation. */
        internal fun preview(code: String, starter: String): String {
            val fixed = starter.lines().map { it.trim() }.toSet()
            return code.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() && it !in fixed }.orEmpty()
        }

        /** The Lab of one language. */
        fun factory(language: LanguageId) = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as JavaVisualApp
                val container = app.container
                LabViewModel(
                    registry = container.registry,
                    language = language,
                    interpreter = container.interpreterDispatcher,
                    lab = container.lab,
                    saveScope = container.appScope,
                    snippetTitle = { id -> app.getString(R.string.lab_snippet_title, id) },
                )
            }
        }
    }
}
