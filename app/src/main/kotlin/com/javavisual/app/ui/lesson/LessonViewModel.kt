package com.javavisual.app.ui.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.javavisual.app.JavaVisualApp
import com.javavisual.app.data.db.AttemptEntity
import com.javavisual.app.data.db.ItemProgressEntity
import com.javavisual.app.data.db.LessonProgressEntity
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.data.repo.ProgressRepository
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.app.ui.player.ResolvedNote
import com.javavisual.app.ui.player.playerState
import com.javavisual.app.ui.screenScope
import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.engine.TraceKey
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictOptions
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Phase
import com.javavisual.lesson.model.PredictItem
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.TraceItem
import com.javavisual.lesson.model.WatchSegment
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.Token
import com.javavisual.trace.Trace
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

/** A program shown standing still, above a question. */
data class CodeView(
    val source: String,
    val tokens: List<Token>,
    /** 1-based lines that are not wrapper. */
    val editableLines: IntRange,
)

/** The Predict phase: its questions one after the other, then a closing page. */
data class PredictUi(
    /** 0 until [count] - 1 is a question; [count] is the closing page. */
    val page: Int,
    val count: Int,
    val itemId: String,
    val prompt: String,
    /** Null while the question is being made ready, and on the closing page. */
    val code: CodeView?,
    val input: InputKind,
    /** For a choice: what the learner picks from. */
    val options: List<String>,
    val canGoNext: Boolean,
    /** Every question has been answered correctly. */
    val complete: Boolean,
    /** The question before this page was just answered correctly. */
    val solved: Boolean,
    /** The phase after this one may be opened. */
    val nextPhaseOpen: Boolean,
) {
    val onClosing: Boolean get() = page == count
}

/** The Trace phase: its tables one after the other, then a closing page. */
data class TraceUi(
    val page: Int,
    val count: Int,
    val itemId: String,
    val prompt: String,
    val code: CodeView?,
    /** The column heads. */
    val columns: List<String>,
    /** `cells[row][column]`: the text of a cell that is given, null for one the learner fills. */
    val cells: List<List<String?>>,
    val canGoNext: Boolean,
    val complete: Boolean,
    val solved: Boolean,
    val nextPhaseOpen: Boolean,
) {
    val onClosing: Boolean get() = page == count
}

/** What the learner is told after a wrong answer. The run behind it stays in the ViewModel. */
data class FeedbackUi(val headline: String, val why: String?, val canReplay: Boolean)

/** The run that shows where the thinking went wrong, open on that step. */
data class ReplayUi(val player: PlayerState, val viz: List<VizSpec>, val headline: String, val why: String?)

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
    /** Not null while [shown] is Predict. */
    val predict: PredictUi? = null,
    /** Not null while [shown] is Trace. */
    val trace: TraceUi? = null,
    /** Not null right after a wrong answer, until the learner closes it. */
    val feedback: FeedbackUi? = null,
    /** Not null while a replay is open. It covers the phase. */
    val replay: ReplayUi? = null,
)

/**
 * One lesson: which phases are open (ARCHITECTURE section 7), the phase on screen, and the
 * Watch, Predict and Trace phases. Fix and Write arrive with later milestones.
 */
class LessonViewModel(
    private val lessonId: String,
    private val lessons: LessonRepository,
    private val progress: ProgressRepository,
    private val programs: Programs,
    private val registry: RuntimeRegistry,
    /** Every run goes through this one thread. */
    private val interpreter: CoroutineDispatcher,
    /** Gives the grader of a language. The first call reads the generic feedback file. */
    private val grader: suspend (LanguageId) -> Grader,
    scope: CoroutineScope = screenScope(),
    private val now: () -> Long = System::currentTimeMillis,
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

    /** The predict and trace items answered correctly, as [itemKey]s. */
    private var done: Set<String> = emptySet()

    /** The question or table of the page shown, once its program has run. */
    private var item: ItemView? = null
    private var feedback: Feedback? = null
    private var replay: ReplayUi? = null
    private var solved = false
    private var grading = false

    private sealed interface ItemView {
        val program: Program
        val code: CodeView
    }

    private class PredictView(val item: PredictItem, override val code: CodeView, val options: List<String>) : ItemView {
        override val program: Program get() = item.program
    }

    private class TraceView(val item: TraceItem, override val code: CodeView, val key: TraceKey) : ItemView {
        override val program: Program get() = item.program

        fun given(row: Int, column: Int): Boolean = item.given.any { it.size == 2 && it[0] == row && it[1] == column }
    }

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
            // Read before the first page is chosen: Predict and Trace open on the first item not done.
            done = doneKeys(progress.items(lessonId).first())
            launch {
                progress.items(lessonId).collect { stored ->
                    // What was just answered may not be stored yet; nothing is ever un-done.
                    done = done + doneKeys(stored)
                    publish()
                }
            }
            var first = true
            progress.progress(lessonId).collect { stored ->
                row = stored
                if (first && stored != null) {
                    first = false
                    shown = current().coerceIn(STEPPER.first(), STEPPER.last())
                    openPhase()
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
        solved = false
        openPhase()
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

    // ---- Predict and Trace ----

    /** The learner's answer to the question on screen: the option picked, the line typed, or the grid's text. */
    fun submitPredict(answer: String) {
        val view = item as? PredictView ?: return
        if (shown != Phase.PREDICT || grading) return
        grade(Phase.PREDICT, view.item.id, answer) { it.gradePredict(lesson, view.item, answer) }
    }

    /**
     * The table on screen as the learner filled it, `typed[row][column]`. What is typed for a
     * given cell does not count: the given value is used.
     */
    fun submitTrace(typed: List<List<String>>) {
        val view = item as? TraceView ?: return
        if (shown != Phase.TRACE || grading) return
        val cells = view.key.cells.mapIndexed { r, row ->
            row.mapIndexed { c, value -> if (view.given(r, c)) value else typed.getOrNull(r)?.getOrNull(c).orEmpty() }
        }
        val answer = cells.joinToString("\n") { it.joinToString(",") }
        grade(Phase.TRACE, view.item.id, answer) { it.gradeTrace(lesson, view.item, cells) }
    }

    /** Closes the sheet with the explanation. The question stays as the learner left it. */
    fun dismissFeedback() {
        feedback = null
        publish()
    }

    /** Opens the run behind the explanation on the step it names. */
    fun openReplay() {
        val told = feedback ?: return
        val shownRun = told.replay ?: return
        val view = item ?: return
        val assembled = programs.assemble(language(), view.program)
        replay = ReplayUi(playerState(shownRun.trace, registry, assembled, shownRun.stepIndex), shownRun.viz, told.headline, told.why)
        feedback = null
        publish()
    }

    /** Back to the question, to try again. */
    fun closeReplay() {
        if (replay == null) return
        replay?.player?.playing = false
        replay = null
        publish()
    }

    private fun grade(phase: Phase, itemId: String, answer: String, check: (Grader) -> Feedback?) {
        grading = true
        solved = false
        viewModelScope.launch {
            try {
                val judge = grader(language())
                val result = withContext(interpreter) { check(judge) }
                progress.recordAttempt(
                    AttemptEntity(
                        lessonId = lessonId,
                        phase = phase.name,
                        itemId = itemId,
                        at = now(),
                        answer = answer,
                        correct = result == null,
                        misconceptionId = result?.misconceptionId,
                        replayStep = result?.replay?.stepIndex,
                    ),
                )
                if (result == null) onSolved(phase, itemId) else feedback = result
            } finally {
                grading = false
            }
            publish()
        }
    }

    /** A right answer: the item is done and the next one that is not appears, or the closing page. */
    private suspend fun onSolved(phase: Phase, itemId: String) {
        progress.markItemDone(lessonId, phase, itemId)
        done = done + itemKey(phase.name, itemId)
        val ids = itemIds(phase)
        val all = ids.all { itemKey(phase.name, it) in done }
        // The phase is complete; the next one opens. The learner is taken to the closing page, not further.
        if (all && current() == phase) progress.setPhase(lessonId, phase.next())
        feedback = null
        if (shown != phase) return
        solved = true
        page = if (all) ids.size else ids.indexOfFirst { itemKey(phase.name, it) !in done }
        loadPage()
    }

    private fun itemIds(phase: Phase): List<String> = when (phase) {
        Phase.PREDICT -> lesson.predict.map { it.id }
        Phase.TRACE -> lesson.trace.map { it.id }
        else -> emptyList()
    }

    private fun itemsComplete(phase: Phase): Boolean =
        itemIds(phase).let { ids -> ids.isNotEmpty() && ids.all { itemKey(phase.name, it) in done } }

    private fun predictView(asked: PredictItem): PredictView {
        val trace = traceOf(asked.program, asked.id)
        val options = if (asked.input == InputKind.CHOICE) predictOptions(lesson.id, asked, trace) else emptyList()
        return PredictView(asked, codeView(asked.program), options)
    }

    private fun traceView(asked: TraceItem): TraceView =
        TraceView(asked, codeView(asked.program), traceTable(asked, traceOf(asked.program, asked.id)))

    private fun codeView(program: Program): CodeView {
        val assembled = programs.assemble(language(), program)
        return CodeView(
            source = assembled.source,
            tokens = registry.get(language()).tokenize(assembled.source),
            editableLines = assembled.editableFromLine until assembled.editableFromLine + assembled.editableLineCount,
        )
    }

    private fun traceOf(program: Program, itemId: String): Trace = when (val result = programs.run(language(), program)) {
        is RunResult.Ran -> result.trace
        // LessonAssetsTest runs every program of every lesson, so this is a broken build.
        is RunResult.Rejected -> error("$lessonId $itemId: the lesson's program does not run: ${result.diagnostics}")
    }

    private fun language() = LanguageId(lesson.language)

    // ---- Pages: watch segments, questions, tables ----

    private fun openPhase() {
        replay?.player?.playing = false
        replay = null
        feedback = null
        when (shown) {
            Phase.WATCH -> openWatch()
            Phase.PREDICT, Phase.TRACE -> openItems()
            else -> closeRun()
        }
    }

    /** Opens Watch on the first segment not yet watched, or on the first one when all are. */
    private fun openWatch() {
        val watched = watched()
        page = lesson.watch.indexOfFirst { it.id !in watched }.coerceAtLeast(0)
        loadPage()
    }

    /** Opens Predict or Trace on the first item not done, or on the first one when all are. */
    private fun openItems() {
        page = itemIds(shown).indexOfFirst { itemKey(shown.name, it) !in done }.coerceAtLeast(0)
        loadPage()
    }

    private fun pageCount(): Int = if (shown == Phase.WATCH) lesson.watch.size else itemIds(shown).size

    private fun showPage(target: Int) {
        if (shown !in PAGED || target !in 0..pageCount() || !pageOpen(target)) return
        page = target
        solved = false
        feedback = null
        loadPage()
        publish()
    }

    /**
     * A segment opens when every segment before it has been watched, and the takeaways when
     * all have. In the same way a question or a table opens when every one before it is done.
     */
    private fun pageOpen(target: Int): Boolean {
        if (progress.unlockAll) return true
        if (shown == Phase.WATCH) {
            val watched = watched()
            return lesson.watch.take(target).all { it.id in watched }
        }
        return itemIds(shown).take(target).all { itemKey(shown.name, it) in done }
    }

    private fun loadPage() {
        closeRun()
        when (shown) {
            Phase.WATCH -> {
                val segment = lesson.watch.getOrNull(page) ?: return
                running = viewModelScope.launch {
                    val made = withContext(interpreter) { runSegment(segment) }
                    run = made
                    publish()
                }
            }
            Phase.PREDICT -> {
                val asked = lesson.predict.getOrNull(page) ?: return
                running = viewModelScope.launch {
                    val made = withContext(interpreter) { predictView(asked) }
                    item = made
                    publish()
                }
            }
            Phase.TRACE -> {
                val asked = lesson.trace.getOrNull(page) ?: return
                running = viewModelScope.launch {
                    val made = withContext(interpreter) { traceView(asked) }
                    item = made
                    publish()
                }
            }
            else -> {}
        }
    }

    private fun closeRun() {
        running?.cancel()
        running = null
        run?.player?.playing = false
        run = null
        item = null
    }

    private fun runSegment(segment: WatchSegment): SegmentRun {
        val assembled = programs.assemble(language(), segment.program)
        val trace = when (val result = programs.run(language(), segment.program, segment.detail)) {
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
            // Predict and Trace are also complete when every item is done, whatever phase is stored.
            phases = STEPPER.map { PhaseTab(it, enabled(it), phaseComplete(it, current(), passed()) || itemsComplete(it)) },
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
            predict = if (shown == Phase.PREDICT) predictUi() else null,
            trace = if (shown == Phase.TRACE) traceUi() else null,
            feedback = feedback?.let { FeedbackUi(it.headline, it.why, it.replay != null) },
            replay = replay,
        )
    }

    private fun predictUi(): PredictUi {
        val asked = lesson.predict.getOrNull(page)
        val view = (item as? PredictView)?.takeIf { it.item === asked }
        return PredictUi(
            page = page,
            count = lesson.predict.size,
            itemId = asked?.id.orEmpty(),
            prompt = asked?.prompt.orEmpty(),
            code = view?.code,
            input = asked?.input ?: InputKind.CHOICE,
            options = view?.options.orEmpty(),
            canGoNext = page < lesson.predict.size && pageOpen(page + 1),
            complete = itemsComplete(Phase.PREDICT),
            solved = solved,
            nextPhaseOpen = enabled(Phase.TRACE),
        )
    }

    private fun traceUi(): TraceUi {
        val asked = lesson.trace.getOrNull(page)
        val view = (item as? TraceView)?.takeIf { it.item === asked }
        return TraceUi(
            page = page,
            count = lesson.trace.size,
            itemId = asked?.id.orEmpty(),
            prompt = asked?.prompt.orEmpty(),
            code = view?.code,
            columns = asked?.columns?.map { it.label }.orEmpty(),
            cells = view?.let { v -> v.key.cells.mapIndexed { r, row -> row.mapIndexed { c, value -> value.takeIf { v.given(r, c) } } } }.orEmpty(),
            canGoNext = page < lesson.trace.size && pageOpen(page + 1),
            complete = itemsComplete(Phase.TRACE),
            solved = solved,
            nextPhaseOpen = enabled(Phase.FIX),
        )
    }

    companion object {
        /** The phases the stepper shows, in order. */
        val STEPPER = listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE, Phase.FIX, Phase.WRITE)

        /** The phases that are a row of pages with Back and Next. */
        private val PAGED = setOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE)

        /** Where a lesson starts. The warm-up is built in M10; until then every lesson starts at Watch. */
        val FIRST_PHASE = Phase.WATCH

        private fun itemKey(phase: String, itemId: String) = "$phase/$itemId"

        private fun doneKeys(items: List<ItemProgressEntity>): Set<String> =
            items.filter { it.done }.map { itemKey(it.phase, it.itemId) }.toSet()

        private fun Phase.next(): Phase = Phase.entries[ordinal + 1]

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
                LessonViewModel(
                    lessonId, container.lessons, container.progress, container.programs, container.registry,
                    container.interpreterDispatcher, container::grader,
                )
            }
        }
    }
}
