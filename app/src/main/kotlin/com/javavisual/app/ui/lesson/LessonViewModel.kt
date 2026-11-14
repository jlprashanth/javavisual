package com.javavisual.app.ui.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.data.repo.ProgressRepository
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.app.ui.player.ResolvedNote
import com.javavisual.app.ui.player.playerState
import com.javavisual.app.ui.screenScope
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Phase
import com.javavisual.lesson.model.WatchSegment
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.viz.VizSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One entry of the phase stepper. */
data class PhaseTab(
    val phase: Phase,
    /** The learner may open it. */
    val enabled: Boolean,
    val complete: Boolean,
)

/** One watch segment, run and ready to be stepped through. */
data class SegmentRun(
    val segmentId: String,
    val player: PlayerState,
    val viz: List<VizSpec>,
    val notes: List<ResolvedNote>,
)

/** The Watch phase: its segments one after the other, then the takeaways. */
data class WatchUi(
    /** 0 until [segmentCount] - 1 is a segment; [segmentCount] is the page of takeaways. */
    val page: Int,
    val segmentCount: Int,
    /** The title of the segment shown. Empty on the takeaways page. */
    val title: String,
    /** The segment's run. Null while it is being made, and on the takeaways page. */
    val run: SegmentRun?,
    /** The page after this one may be opened. */
    val canGoNext: Boolean,
    /** Every segment has been stepped to its end. */
    val complete: Boolean,
    val takeaways: List<String>,
) {
    val onTakeaways: Boolean get() = page == segmentCount
}

data class LessonUiState(
    /** False until the lesson and its progress have been read. */
    val loaded: Boolean = false,
    /** The lesson is locked: the screen closes itself. */
    val locked: Boolean = false,
    val day: Int = 0,
    val title: String = "",
    val phases: List<PhaseTab> = emptyList(),
    /** The phase on screen. */
    val shown: Phase = Phase.WATCH,
    /** Not null while [shown] is Watch. */
    val watch: WatchUi? = null,
)

/**
 * One lesson: which phases are open (ARCHITECTURE section 7), the phase on screen, and the
 * Watch phase. The other phases arrive with later milestones.
 */
class LessonViewModel(
    private val lessonId: String,
    private val lessons: LessonRepository,
    private val progress: ProgressRepository,
    private val programs: Programs,
    private val registry: RuntimeRegistry,
    /** Every run goes through this one thread. */
    private val interpreter: CoroutineDispatcher,
    scope: CoroutineScope = screenScope(),
) : ViewModel(scope) {
    private val _state = MutableStateFlow(LessonUiState())
    val state: StateFlow<LessonUiState> = _state.asStateFlow()

    private lateinit var lesson: Lesson
    private var row: LessonProgressEntity? = null

    /** The phase the learner is looking at. It changes only when the learner asks. */
    private var shown: Phase = Phase.WATCH
    private var page = 0
    private var run: SegmentRun? = null
    private var running: Job? = null

    init {
        viewModelScope.launch {
            val loaded = lessons.lesson(lessonId)
            val course = lessons.course(LanguageId(loaded.language))
            if (progress.lessonStates(course).first()[lessonId] == LessonState.LOCKED) {
                _state.value = LessonUiState(loaded = true, locked = true)
                return@launch
            }
            lesson = loaded
            progress.start(lessonId, FIRST_PHASE)
            var first = true
            progress.progress(lessonId).collect { stored ->
                row = stored
                if (first && stored != null) {
                    first = false
                    shown = current().coerceIn(STEPPER.first(), STEPPER.last())
                    if (shown == Phase.WATCH) openWatch()
                }
                publish()
            }
        }
    }

    /** The learner tapped a phase of the stepper. A phase that is not open stays closed. */
    fun selectPhase(phase: Phase) {
        if (!_state.value.loaded || _state.value.locked) return
        if (phase !in STEPPER || !enabled(phase) || phase == shown) return
        shown = phase
        if (phase == Phase.WATCH) openWatch() else closeRun()
        publish()
    }

    fun nextPage() = showPage(page + 1)

    fun previousPage() = showPage(page - 1)

    /** The learner stepped the segment on screen to its last step. */
    fun onSegmentEnd(segmentId: String) {
        if (segmentId in watched()) return
        viewModelScope.launch {
            progress.markSegmentWatched(lessonId, segmentId)
            val all = lesson.watch.all { it.id == segmentId || it.id in watched() }
            // Watch is complete; the next phase opens. The learner stays where they are.
            if (all && current() == Phase.WATCH) progress.setPhase(lessonId, Phase.PREDICT)
        }
    }

    // ---- Watch ----

    /** Opens Watch on the first segment not yet watched, or on the first one when all are. */
    private fun openWatch() {
        val watched = watched()
        page = lesson.watch.indexOfFirst { it.id !in watched }.coerceAtLeast(0)
        loadPage()
    }

    private fun showPage(target: Int) {
        if (shown != Phase.WATCH || target !in 0..lesson.watch.size || !pageOpen(target)) return
        page = target
        loadPage()
        publish()
    }

    /** A segment opens when every segment before it has been watched; the takeaways when all have. */
    private fun pageOpen(target: Int): Boolean {
        if (progress.unlockAll) return true
        val watched = watched()
        return lesson.watch.take(target).all { it.id in watched }
    }

    private fun loadPage() {
        closeRun()
        val segment = lesson.watch.getOrNull(page) ?: return
        running = viewModelScope.launch {
            val made = withContext(interpreter) { runSegment(segment) }
            run = made
            publish()
        }
    }

    private fun closeRun() {
        running?.cancel()
        running = null
        run?.player?.playing = false
        run = null
    }

    private fun runSegment(segment: WatchSegment): SegmentRun {
        val language = LanguageId(lesson.language)
        val assembled = programs.assemble(language, segment.program)
        val trace = when (val result = programs.run(language, segment.program, segment.detail)) {
            is RunResult.Ran -> result.trace
            // LessonAssetsTest runs every program of every lesson, so this is a broken build.
            is RunResult.Rejected -> error("$lessonId ${segment.id}: the lesson's program does not run: ${result.diagnostics}")
        }
        val notes = segment.notes.mapNotNull { note -> trace.find(note.at)?.let { ResolvedNote(it, note.text) } }
        return SegmentRun(segment.id, playerState(trace, registry, assembled), segment.viz, notes)
    }

    // ---- Gating ----

    private fun current(): Phase = row?.currentPhase?.let { name -> Phase.entries.firstOrNull { it.name == name } } ?: FIRST_PHASE

    private fun passed(): Boolean = row?.state == LessonProgressEntity.PASSED

    private fun watched(): List<String> = ProgressRepository.watchedSegments(row)

    private fun enabled(phase: Phase): Boolean = phaseEnabled(phase, current(), passed(), progress.unlockAll)

    private fun publish() {
        if (!::lesson.isInitialized || row == null) return
        val watched = watched()
        val complete = lesson.watch.all { it.id in watched }
        _state.value = LessonUiState(
            loaded = true,
            day = lesson.day,
            title = lesson.title,
            phases = STEPPER.map { PhaseTab(it, enabled(it), phaseComplete(it, current(), passed())) },
            shown = shown,
            watch = if (shown != Phase.WATCH) null else WatchUi(
                page = page,
                segmentCount = lesson.watch.size,
                title = lesson.watch.getOrNull(page)?.title.orEmpty(),
                run = run,
                canGoNext = page < lesson.watch.size && pageOpen(page + 1),
                complete = complete,
                takeaways = lesson.takeaways,
            ),
        )
    }

    companion object {
        /** The phases the stepper shows, in order. */
        val STEPPER = listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE, Phase.FIX, Phase.WRITE)

        /** Where a lesson starts. The warm-up is built in M10; until then every lesson starts at Watch. */
        val FIRST_PHASE = Phase.WATCH

        /**
         * Inside a lesson the current phase must be completed to reach the next; earlier
         * phases can always be reopened; in a passed lesson, and in a verification build,
         * every phase is open.
         */
        fun phaseEnabled(phase: Phase, current: Phase, passed: Boolean, unlockAll: Boolean): Boolean =
            unlockAll || passed || phase <= current

        fun phaseComplete(phase: Phase, current: Phase, passed: Boolean): Boolean = passed || phase < current

        fun factory(lessonId: String) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as JavaVisualApp).container
                LessonViewModel(lessonId, container.lessons, container.progress, container.programs, container.registry, container.interpreterDispatcher)
            }
        }
    }
}
