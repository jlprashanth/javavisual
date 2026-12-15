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
import com.javavisual.app.data.db.WarmupResultEntity
import com.javavisual.app.data.repo.LessonRepository
import com.javavisual.app.data.repo.LessonState
import com.javavisual.app.data.repo.ProgressRepository
import com.javavisual.app.ui.player.PlayerState
import com.javavisual.app.ui.player.ResolvedNote
import com.javavisual.app.ui.player.playerState
import com.javavisual.app.ui.screenScope
import com.javavisual.lesson.engine.Feedback
import com.javavisual.lesson.engine.Grader
import com.javavisual.lesson.engine.Hints
import com.javavisual.lesson.engine.Misconceptions
import com.javavisual.lesson.engine.Normalize
import com.javavisual.lesson.engine.Programs
import com.javavisual.lesson.engine.TestReport
import com.javavisual.lesson.engine.TraceKey
import com.javavisual.lesson.engine.find
import com.javavisual.lesson.engine.predictOptions
import com.javavisual.lesson.engine.testName
import com.javavisual.lesson.engine.traceTable
import com.javavisual.lesson.model.InputKind
import com.javavisual.lesson.model.Lesson
import com.javavisual.lesson.model.Mutant
import com.javavisual.lesson.model.Phase
import com.javavisual.lesson.model.PredictItem
import com.javavisual.lesson.model.Program
import com.javavisual.lesson.model.TestCase
import com.javavisual.lesson.model.TraceItem
import com.javavisual.lesson.model.WatchSegment
import com.javavisual.trace.Assembled
import com.javavisual.trace.Diagnostic
import com.javavisual.trace.EditorProfile
import com.javavisual.trace.LanguageId
import com.javavisual.trace.RunResult
import com.javavisual.trace.RuntimeRegistry
import com.javavisual.trace.Token
import com.javavisual.trace.Trace
import com.javavisual.trace.WriteMode
import com.javavisual.trace.viz.VizSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    /** The phase after this one may be opened. */
    val nextPhaseOpen: Boolean,
    /**
     * The right answer just given to the question on screen. The question stays, marked
     * right, until the learner taps Next (M18). Null for a question not yet answered.
     */
    val solved: String? = null,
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
    val nextPhaseOpen: Boolean,
) {
    val onClosing: Boolean get() = page == count
}

/**
 * What the learner is told after a wrong answer. The run behind it stays in the ViewModel.
 * [retry] is false for the warm-up, which is asked once: closing the explanation goes on.
 */
data class FeedbackUi(val headline: String, val why: String?, val canReplay: Boolean, val retry: Boolean = true)

/**
 * The run that shows where the thinking went wrong, open on that step.
 *
 * Hint 3 is shown the same way: a correct run with [hideSource] set, and [correctRunOf]
 * naming the test it runs on (`n = 4`).
 */
data class ReplayUi(
    val player: PlayerState,
    val viz: List<VizSpec>,
    val headline: String,
    val why: String?,
    val hideSource: Boolean = false,
    val correctRunOf: String? = null,
)

/** The warm-up: a predict question of an earlier lesson, and after a wrong answer the segment that teaches it. */
data class WarmupUi(
    /** The day of the lesson the question comes from. */
    val sourceDay: Int,
    val itemId: String,
    val prompt: String,
    /** Null while the question is being made ready. */
    val code: CodeView?,
    val input: InputKind,
    val options: List<String>,
    /** The one answer has been given. */
    val answered: Boolean,
    /** The answer was wrong and its explanation is closed: the earlier lesson's segment is on screen. */
    val reviewing: Boolean,
    val reviewTitle: String,
    /** Null while the segment is being run. */
    val review: SegmentRun?,
    /** The segment has been stepped to its last step: the lesson may go on. */
    val reviewEnded: Boolean,
    /** The answer was right: it stays on screen, marked right, until Next goes on to Watch (M18). */
    val solved: String? = null,
)

/** The hints of the Write phase that failed runs have opened so far. */
data class HintUi(
    /** Hint 1, then hint 2. */
    val texts: List<String>,
    /** Hint 3: a correct run with its source hidden. */
    val canWatch: Boolean,
    /** How many more failed runs open the next hint. Null when all are open. */
    val runsToNext: Int?,
) {
    /** There is something to show. */
    val open: Boolean get() = texts.isNotEmpty()
}

/** What the editor of Fix and Write needs besides the learner's text: the fixed lines around it, and the language's keys. */
data class EditorFrame(
    /** The lines above the learner's code: the wrapper and the test's input lines. */
    val header: String,
    /** The lines below it. */
    val footer: String,
    /** The number of the first editable line in the whole program. */
    val firstLineNumber: Int,
    /** How many characters the wrapper moves the learner's code to the right. */
    val indent: Int,
    val profile: EditorProfile,
)

/** The text an editor starts from. A new [serial] means: forget the editor, start from [text]. */
data class StartCode(val serial: Int, val text: String)

/** The test shown inside the problem statement, with what the program must print for it. */
data class ExampleUi(val name: String, val expected: String)

/** One test in the list of results. */
data class TestRow(
    val id: String,
    /** The label of an edge test. Null for any other test. */
    val label: String?,
    /** The test's input, as `n = 3`. Null for an edge test that has not failed yet: it is listed by its label only. */
    val input: String?,
    val passed: Boolean,
)

/** What a run of the tests gave. */
data class TestsUi(
    val tests: List<TestRow>,
    /** Every test passed. */
    val passed: Boolean,
    /** A failed run: one sentence on what is wrong in the first failed test. */
    val headline: String?,
    /** The misconception behind it, when one was recognised. */
    val why: String?,
    val canReplay: Boolean,
    /** A wrong output: what the first failed test should have printed and what it printed, and where the two first differ (from 1). */
    val expected: String?,
    val actual: String?,
    val line: Int,
    val column: Int,
    /** Fix, passed: the explanation of the bug. */
    val bugWhy: String?,
    /** Fix, passed: Write may be opened. */
    val nextPhaseOpen: Boolean,
) {
    val passedCount: Int get() = tests.count { it.passed }
}

/** Fix or Write: the task, the editor, and the result of the last run. */
data class CodeUi(
    val phase: Phase,
    /** Fix: the story. Write: the lines of the prompt. */
    val task: List<String>,
    /** Write only. */
    val example: ExampleUi?,
    /** Null while the phase is being made ready. */
    val frame: EditorFrame?,
    val start: StartCode,
    /** Why the program could not run. Empty after the next edit. */
    val diagnostics: List<Diagnostic>,
    /** The program did not fit the tests (a missing input variable, a method the tests cannot call): what must change. */
    val rejectedWhy: String?,
    /** Write only. */
    val hint: HintUi?,
    /** The tests are running. */
    val running: Boolean,
    /** Not null: the tests ran, and their result is on screen instead of the editor. */
    val result: TestsUi?,
    /** Fix: the code that was given can be brought back. */
    val canReset: Boolean,
)

/** The lesson after this one in the course. */
data class NextLesson(val id: String, val day: Int, val title: String)

/**
 * The page of a passed lesson. [next] is null after the last lesson of the course. [yours] is
 * the code that passed, [solution] the lesson's own: the only place it is ever shown. Both
 * are null while they are being made ready.
 */
data class DoneUi(val next: NextLesson?, val yours: CodeView? = null, val solution: CodeView? = null)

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
    /** Not null while [shown] is the warm-up. */
    val warmup: WarmupUi? = null,
    /** Not null while [shown] is Watch. */
    val watch: WatchUi? = null,
    /** Not null while [shown] is Predict. */
    val predict: PredictUi? = null,
    /** Not null while [shown] is Trace. */
    val trace: TraceUi? = null,
    /** Not null while [shown] is Fix or Write. */
    val code: CodeUi? = null,
    /** Not null while [shown] is Done: the lesson is passed. */
    val done: DoneUi? = null,
    /** Not null right after a wrong answer, until the learner closes it. */
    val feedback: FeedbackUi? = null,
    /** Not null while a replay is open. It covers the phase. */
    val replay: ReplayUi? = null,
)

/**
 * One lesson: which phases are open (ARCHITECTURE section 7), the phase on screen, and what
 * each phase shows. A lesson is passed here and nowhere else: when the code of the Write
 * phase passes every test.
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
    /** Drafts are saved here, so a save that has started finishes although the screen is gone. */
    private val saveScope: CoroutineScope,
    scope: CoroutineScope = screenScope(),
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel(scope) {
    private val _state = MutableStateFlow(LessonUiState())
    val state: StateFlow<LessonUiState> = _state.asStateFlow()

    private lateinit var lesson: Lesson
    private var row: LessonProgressEntity? = null
    private var nextLesson: NextLesson? = null

    /** The phase the learner is looking at. It changes only when the learner asks, and when the lesson is passed. */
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
    private var grading = false

    /** The right answer just given to the predict question on screen; it waits for Next. Gone when the page changes. */
    private var solved: String? = null

    // ---- Fix and Write ----

    /** The phase with the editor on screen, once it is ready. */
    private var session: CodeSession? = null

    /** The text in each editor: what the learner wrote last. Read from the draft when the phase first opens. */
    private val texts = HashMap<Phase, String>()

    /** The same as it is stored. */
    private val storedTexts = HashMap<Phase, String>()

    /** Goes up when an editor must start again from [texts]. */
    private val serials = HashMap<Phase, Int>()

    /** Counts edits, so the result of a run that ends after the code changed is dropped. */
    private var edits = 0
    private var diagnostics: List<Diagnostic> = emptyList()
    private var testing = false
    private var tested: TestedRun? = null

    /** The edge tests that have failed since the lesson was opened, as [itemKey]s: their input is shown from then on. */
    private var revealed: Set<String> = emptySet()

    /** The fixed code passed its tests since the lesson was opened. */
    private var fixPassed = false
    private var pendingSave: Job? = null
    private val saving = Mutex()

    /** The reason the last program was rejected, when it did not fit the tests. Gone after the next edit. */
    private var rejectedWhy: String? = null

    /** The last failed run of Write since the lesson was opened: hint 3 runs on its first failed test. */
    private var lastFailedWrite: TestReport? = null

    /** The two programs of the Done page, once they are ready. */
    private var doneView: DoneView? = null

    // ---- Warm-up ----

    /** The earlier lesson the warm-up question comes from, and the question. */
    private var warmupSource: Lesson? = null
    private var warmupItem: PredictItem? = null
    private var warmupAnswered = false
    private var warmupReviewing = false
    private var warmupReviewEnded = false

    /** The right answer to the warm-up question; it waits for Next. */
    private var warmupSolved: String? = null

    private class DoneView(val yours: CodeView?, val solution: CodeView)

    /** The newest save asked for, and the newest one written, per phase. */
    private var saveAsked = 0L
    private val saveWritten = HashMap<Phase, Long>()

    /** What Fix or Write works with: the tests, the reference code, and the editor's frame. */
    private class CodeSession(
        val phase: Phase,
        val mode: WriteMode,
        val tests: List<TestCase>,
        /** `fix.fixed` or `write.solution`: it defines every expected output and is never shown. */
        val reference: List<String>,
        val mutants: List<Mutant>,
        val strictWhitespace: Boolean,
        val frame: EditorFrame,
        val example: ExampleUi?,
    )

    /** A run of the tests, and what is needed to replay its first failed test. */
    private class TestedRun(
        val report: TestReport,
        /** Null when every test passed. */
        val feedback: Feedback?,
        /** The learner's code with the first failed test around it. */
        val assembled: Assembled?,
        val viz: List<VizSpec>,
    )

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
            nextLesson = course.lessonIds.getOrNull(course.lessonIds.indexOf(lessonId) + 1)?.let { id ->
                lessons.lesson(id).let { NextLesson(id, it.day, it.title) }
            }
            progress.start(lessonId, firstPhase(loaded))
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
                    // A passed lesson opens on its Done page; every phase can be reopened from the stepper.
                    shown = when {
                        passed() -> Phase.DONE
                        // The warm-up is not a step of the stepper: it comes before it, once.
                        current() == Phase.WARMUP && lesson.warmup != null -> Phase.WARMUP
                        else -> current().coerceIn(STEPPER.first(), STEPPER.last())
                    }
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
        // What was typed in the phase being left is stored before it goes off the screen.
        saveDrafts()
        shown = phase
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
        if (shown != Phase.PREDICT || grading || solved != null) return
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
        reviewAfterWarmup()
        publish()
    }

    /** Opens the run behind the explanation on the step it names. */
    fun openReplay() {
        if (shown in CODE) {
            // The learner's own code, with the failed test's lines around it dimmed as in the editor.
            val ran = tested ?: return
            val told = ran.feedback ?: return
            val shownRun = told.replay ?: return
            replay = ReplayUi(playerState(shownRun.trace, registry, ran.assembled, shownRun.stepIndex), ran.viz, told.headline, told.why)
            publish()
            return
        }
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
        reviewAfterWarmup()
        publish()
    }

    // ---- Warm-up ----

    /**
     * The learner's one answer to the warm-up question (ARCHITECTURE section 6.7). It is
     * stored, right or wrong. Right: the answer stays on screen, marked right, and Next goes on
     * to Watch (M18); a lesson left before Next opens on Watch. Wrong: the explanation
     * and its replay as in Predict, and when they are closed, the segment that teaches it.
     */
    fun submitWarmup(answer: String) {
        val source = warmupSource ?: return
        val asked = warmupItem ?: return
        if (shown != Phase.WARMUP || warmupAnswered || grading || item == null) return
        grading = true
        viewModelScope.launch {
            try {
                val judge = grader(language())
                val result = withContext(interpreter) { judge.gradePredict(source, asked, answer) }
                warmupAnswered = true
                progress.saveWarmup(WarmupResultEntity(lessonId, source.id, asked.id, correct = result == null, at = now()))
                progress.recordAttempt(
                    AttemptEntity(
                        lessonId = lessonId,
                        phase = Phase.WARMUP.name,
                        itemId = asked.id,
                        at = now(),
                        answer = answer,
                        correct = result == null,
                        misconceptionId = result?.misconceptionId,
                        replayStep = result?.replay?.stepIndex,
                    ),
                )
                // Right: the answer stays on screen, marked right, until Next. It is already stored.
                if (result == null) warmupSolved = answer else feedback = result
            } finally {
                grading = false
            }
            publish()
        }
    }

    /** The learner stepped the review segment to its last step. */
    fun onWarmupReviewEnd() {
        if (shown != Phase.WARMUP || !warmupReviewing || warmupReviewEnded) return
        warmupReviewEnded = true
        publish()
    }

    /** Next, under a warm-up question answered right: on to Watch. */
    fun nextAfterWarmup() {
        if (shown != Phase.WARMUP || warmupSolved == null) return
        viewModelScope.launch {
            leaveWarmup()
            publish()
        }
    }

    /** After the review: on to Watch. */
    fun finishWarmup() {
        if (shown != Phase.WARMUP || !warmupReviewing || !warmupReviewEnded) return
        viewModelScope.launch {
            leaveWarmup()
            publish()
        }
    }

    /** The warm-up is complete: Watch opens, and the learner is taken there. */
    private suspend fun leaveWarmup() {
        if (current() == Phase.WARMUP) progress.setPhase(lessonId, Phase.WATCH)
        shown = Phase.WATCH
        openPhase()
    }

    /** A wrong warm-up answer whose explanation and replay are closed is followed by the review. */
    private fun reviewAfterWarmup() {
        if (shown != Phase.WARMUP || !warmupAnswered || warmupReviewing || feedback != null || replay != null) return
        running?.cancel()
        running = viewModelScope.launch {
            loadReview()
            publish()
        }
    }

    /** Runs the watch segment of the earlier lesson that the question's `review` names. */
    private suspend fun loadReview() {
        val source = warmupSource ?: return
        val asked = warmupItem ?: return
        warmupReviewing = true
        item = null
        val segment = source.watch.firstOrNull { it.id == asked.review } ?: source.watch.first()
        val made = withContext(interpreter) { runSegment(segment) }
        run = made
    }

    /**
     * Opens the warm-up: the question, or, when it was answered wrongly on an earlier visit
     * and the review was not finished, the review. It is never asked twice.
     */
    private fun openWarmup() {
        closeRun()
        val ref = lesson.warmup ?: return
        warmupAnswered = false
        warmupReviewing = false
        warmupReviewEnded = false
        warmupSolved = null
        running = viewModelScope.launch {
            val source = lessons.lesson(ref.lesson)
            // LessonAssetsTest checks rule V05, so the item is there.
            val asked = source.predict.first { it.id == ref.item }
            warmupSource = source
            warmupItem = asked
            val stored = progress.warmup(lessonId)
            when {
                stored == null -> {
                    val made = withContext(interpreter) { warmupView(source, asked) }
                    item = made
                }
                stored.correct -> leaveWarmup()
                else -> {
                    warmupAnswered = true
                    loadReview()
                }
            }
            publish()
        }
    }

    /** The question as its own lesson shows it, with the options in the same order. */
    private fun warmupView(source: Lesson, asked: PredictItem): PredictView {
        val trace = traceOf(asked.program, asked.id)
        val options = if (asked.input == InputKind.CHOICE) predictOptions(source.id, asked, trace) else emptyList()
        return PredictView(asked, codeView(asked.program), options)
    }

    private fun warmupUi(): WarmupUi {
        val source = warmupSource
        val asked = warmupItem
        val view = (item as? PredictView)?.takeIf { it.item === asked }
        return WarmupUi(
            sourceDay = source?.day ?: 0,
            itemId = asked?.id.orEmpty(),
            prompt = asked?.prompt.orEmpty(),
            code = view?.code,
            input = asked?.input ?: InputKind.CHOICE,
            options = view?.options.orEmpty(),
            answered = warmupAnswered,
            reviewing = warmupReviewing,
            reviewTitle = source?.watch?.firstOrNull { it.id == asked?.review }?.title.orEmpty(),
            review = run.takeIf { warmupReviewing },
            reviewEnded = warmupReviewEnded,
            solved = warmupSolved,
        )
    }

    private fun grade(phase: Phase, itemId: String, answer: String, check: (Grader) -> Feedback?) {
        grading = true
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
                if (result == null) onSolved(phase, itemId, answer) else feedback = result
            } finally {
                grading = false
            }
            publish()
        }
    }

    /**
     * A right answer: the item is done, stored at once. In Predict the question stays on
     * screen, marked right, until [nextQuestion]; in Trace the next table that is not done
     * appears at once, or the closing page.
     */
    private suspend fun onSolved(phase: Phase, itemId: String, answer: String) {
        progress.markItemDone(lessonId, phase, itemId)
        done = done + itemKey(phase.name, itemId)
        val ids = itemIds(phase)
        val all = ids.all { itemKey(phase.name, it) in done }
        // The phase is complete; the next one opens. The learner is taken to the closing page, not further.
        if (all && current() == phase) progress.setPhase(lessonId, phase.next())
        feedback = null
        if (shown != phase) return
        if (phase == Phase.PREDICT && ids.getOrNull(page) == itemId) {
            solved = answer
            return
        }
        goToFirstNotDone(phase)
    }

    /** The next item that is not done, or the closing page when all are. */
    private fun goToFirstNotDone(phase: Phase) {
        val ids = itemIds(phase)
        val first = ids.indexOfFirst { itemKey(phase.name, it) !in done }
        page = if (first < 0) ids.size else first
        loadPage()
    }

    /** Next, under a predict question answered right: the next question that is not done, or the closing page. */
    fun nextQuestion() {
        if (shown != Phase.PREDICT || solved == null) return
        feedback = null
        goToFirstNotDone(Phase.PREDICT)
        publish()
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

    // ---- Fix and Write ----

    /** Colors for the editor. Fast enough for every keystroke. */
    fun tokenize(source: String): List<Token> = if (::lesson.isInitialized) registry.get(language()).tokenize(source) else emptyList()

    /**
     * The editor shows [text]. A different text is not what the last diagnostics describe any
     * more, and it is saved as the draft half a second after the last change.
     */
    fun onCodeEdited(text: String) {
        val phase = session?.phase ?: return
        if (phase != shown || texts[phase] == text) return
        texts[phase] = text
        edits++
        pendingSave?.cancel()
        pendingSave = viewModelScope.launch {
            delay(SAVE_DELAY_MILLIS)
            saveDrafts()
        }
        if (diagnostics.isNotEmpty()) {
            diagnostics = emptyList()
            rejectedWhy = null
            publish()
        }
    }

    /** Stores what is in the editors now, if it is not stored yet. Also called when the app goes to the background. */
    fun saveDrafts() {
        pendingSave?.cancel()
        pendingSave = null
        for ((phase, text) in texts) {
            if (storedTexts[phase] == text) continue
            storedTexts[phase] = text
            val asked = ++saveAsked
            saveScope.launch {
                saving.withLock {
                    // Two saves can arrive in the wrong order; an older text never replaces a newer one.
                    if (asked > (saveWritten[phase] ?: 0L)) {
                        progress.saveDraft(lessonId, phase, text)
                        saveWritten[phase] = asked
                    }
                }
            }
        }
    }

    /** Leaving the lesson within the half second after a keystroke must not lose it. */
    override fun onCleared() = saveDrafts()

    /** Fix: brings back the code that was given. The editor starts again from it. */
    fun resetCode() {
        val made = session ?: return
        if (made.phase != Phase.FIX || shown != Phase.FIX || testing) return
        texts[Phase.FIX] = givenCode(Phase.FIX)
        serials[Phase.FIX] = (serials[Phase.FIX] ?: 0) + 1
        edits++
        diagnostics = emptyList()
        rejectedWhy = null
        tested = null
        saveDrafts()
        publish()
    }

    /**
     * Runs the code in the editor on every test of the phase (ARCHITECTURE section 6.5).
     *
     * A program the runtime rejects brings its diagnostics and counts for nothing. A run that
     * executed is stored as an attempt. In Write a failed run is counted, and a run that
     * passes every test passes the lesson: nothing else does.
     */
    fun runCode(text: String) {
        val made = session ?: return
        if (made.phase != shown || testing) return
        onCodeEdited(text)
        saveDrafts()
        val startedAt = edits
        testing = true
        diagnostics = emptyList()
        rejectedWhy = null
        tested = null
        publish()
        viewModelScope.launch {
            try {
                val judge = grader(language())
                val ran = withContext(interpreter) { testCode(judge, made, text.split('\n')) }
                // The code was changed, or the phase was left, while the tests ran.
                if (edits == startedAt && session === made) onTested(made, text, ran)
            } finally {
                testing = false
                publish()
            }
        }
    }

    /**
     * Hint 3 (ARCHITECTURE section 6.6): the reference solution run on the test the learner
     * is failing, shown with its source hidden. Open only after seven failed runs.
     */
    fun openHintRun() {
        if (shown != Phase.WRITE || replay != null) return
        if (!Hints.canWatch(failedRuns())) return
        val test = Hints.failingTest(lesson.write, lastFailedWrite)
        viewModelScope.launch {
            val correct = withContext(interpreter) { Hints.correctRun(programs, lesson, test) }
            if (shown != Phase.WRITE) return@launch
            // No assembled program: nothing of the source is shown, so there is nothing to dim.
            replay = ReplayUi(
                playerState(correct.trace, registry, null, correct.stepIndex), correct.viz, "", null,
                hideSource = correct.hideSource, correctRunOf = testName(test),
            )
            publish()
        }
    }

    private fun failedRuns(): Int = row?.failedWriteRuns ?: 0

    private fun hintUi(): HintUi {
        val failed = failedRuns()
        return HintUi(Hints.texts(lesson.write, failed), Hints.canWatch(failed), Hints.runsUntilNext(failed))
    }

    /** Back to the editor, to try again. */
    fun closeResult() {
        if (tested == null) return
        tested = null
        publish()
    }

    private fun testCode(judge: Grader, made: CodeSession, code: List<String>): TestedRun {
        // The Write names its own views for the replay of the learner's code; the Fix is picked from the run (its views fit the given code only).
        val named = if (made.phase == Phase.WRITE) lesson.write.viz else emptyList()
        // The Fix may tell its own bug in its own words (`fix.feedback`).
        val own = if (made.phase == Phase.FIX) lesson.fix.feedback else emptyList()
        val report = judge.runTests(lesson, made.mode, code, made.tests, made.reference, made.strictWhitespace)
        if (report.passed) return TestedRun(report, null, null, emptyList())
        if (report.rejected.isNotEmpty()) {
            // Nothing ran. The feedback says why, when the code does not fit the tests around it.
            val told = judge.explain(lesson, report, made.mutants, made.reference, made.tests, made.strictWhitespace, named, own)
            return TestedRun(report, told, null, emptyList())
        }
        val feedback = judge.explain(lesson, report, made.mutants, made.reference, made.tests, made.strictWhitespace, named, own)
        val failed = report.results.first { !it.passed }
        val test = made.tests.first { it.id == failed.testId }
        // The lesson's views fit the code that was given, on its first test. Any other run gets the views picked for it.
        val asGiven = made.phase == Phase.FIX && code == lesson.fix.code && test === made.tests.first()
        val viz = if (asGiven) lesson.fix.viz else feedback.replay?.viz.orEmpty()
        return TestedRun(report, feedback, programs.assemble(language(), made.mode, code, test), viz)
    }

    private suspend fun onTested(made: CodeSession, text: String, ran: TestedRun) {
        val report = ran.report
        if (report.rejected.isNotEmpty()) {
            // Nothing ran: no attempt and no failed run.
            diagnostics = Misconceptions.forLearner(report.rejected, report.rejectedIn)
            rejectedWhy = ran.feedback?.why
            return
        }
        val phase = made.phase
        progress.recordAttempt(
            AttemptEntity(
                lessonId = lessonId,
                phase = phase.name,
                itemId = codeItemId(phase),
                at = now(),
                answer = text,
                correct = report.passed,
                misconceptionId = ran.feedback?.misconceptionId,
                replayStep = ran.feedback?.replay?.stepIndex,
            ),
        )
        // An edge test that has failed shows its input from now on.
        revealed = revealed + report.results.filter { !it.passed }.map { itemKey(phase.name, it.testId) }
        when {
            !report.passed -> {
                if (phase == Phase.WRITE) {
                    progress.addFailedWriteRun(lessonId)
                    lastFailedWrite = report
                }
                tested = ran
            }
            phase == Phase.FIX -> {
                // Fix is complete; Write opens. The learner stays on the result, with the explanation of the bug.
                fixPassed = true
                if (current() == Phase.FIX) progress.setPhase(lessonId, Phase.WRITE)
                tested = ran
            }
            else -> {
                // The one thing that passes a lesson.
                progress.markPassed(lessonId)
                shown = Phase.DONE
                openPhase()
            }
        }
    }

    /** Opens Fix or Write: the draft if there is one, else the code the phase starts from, and the editor's frame. */
    private fun openCode() {
        closeRun()
        val phase = shown
        running = viewModelScope.launch {
            if (phase !in texts) {
                val text = progress.draft(lessonId, phase).first() ?: givenCode(phase)
                texts[phase] = text
                storedTexts[phase] = text
            }
            val made = withContext(interpreter) { codeSession(phase) }
            session = made
            publish()
        }
    }

    /** What the editor holds before the learner has written anything: the buggy code in Fix, nothing in Write. */
    private fun givenCode(phase: Phase): String = if (phase == Phase.FIX) lesson.fix.code.joinToString("\n") else ""

    private fun codeSession(phase: Phase): CodeSession {
        if (phase == Phase.FIX) {
            val fix = lesson.fix
            return CodeSession(phase, fix.mode, fix.tests, fix.fixed, emptyList(), fix.strictWhitespace, editorFrame(fix.mode, fix.tests.first()), null)
        }
        val write = lesson.write
        // The editor shows the inputs of the test the problem statement shows.
        val example = write.tests.firstOrNull { it.example } ?: write.tests.first()
        val expected = ExampleUi(testName(example), referenceOutput(write.mode, write.solution, example))
        return CodeSession(phase, write.mode, write.tests, write.solution, write.mutants, write.strictWhitespace, editorFrame(write.mode, example), expected)
    }

    /** The lines the app puts around the learner's code for [test]: found by assembling one empty line of code. */
    private fun editorFrame(mode: WriteMode, test: TestCase): EditorFrame {
        val assembled = programs.assemble(language(), mode, listOf(""), test)
        val lines = assembled.source.removeSuffix("\n").split('\n')
        val before = assembled.editableFromLine - 1
        return EditorFrame(
            header = lines.take(before).joinToString("\n"),
            footer = lines.drop(before + assembled.editableLineCount).joinToString("\n"),
            firstLineNumber = assembled.editableFromLine,
            indent = assembled.indent,
            profile = registry.get(language()).editorProfile,
        )
    }

    /** What the reference code prints for [test], as the tests compare it: without blanks at the ends. */
    private fun referenceOutput(mode: WriteMode, reference: List<String>, test: TestCase): String {
        val source = programs.assemble(language(), mode, reference, test).source
        return when (val result = programs.run(language(), source, Programs.REFERENCE_LIMITS, overrides = test.inputs)) {
            is RunResult.Ran -> Normalize.output(result.trace.stdout)
            // LessonAssetsTest runs every reference program, so this is a broken build.
            is RunResult.Rejected -> error("$lessonId test ${test.id}: the reference code does not run: ${result.diagnostics}")
        }
    }

    // ---- Pages: watch segments, questions, tables ----

    private fun openPhase() {
        replay?.player?.playing = false
        replay = null
        feedback = null
        when (shown) {
            Phase.WATCH -> openWatch()
            Phase.PREDICT, Phase.TRACE -> openItems()
            Phase.FIX, Phase.WRITE -> openCode()
            Phase.WARMUP -> openWarmup()
            Phase.DONE -> openDone()
        }
    }

    /**
     * The Done page: the code that passed the lesson and, under it, the reference solution.
     * Reached only when the lesson is passed; before that the solution's text is in no state.
     */
    private fun openDone() {
        closeRun()
        doneView = null
        running = viewModelScope.launch {
            val write = lesson.write
            val mine = progress.lastCorrectAnswer(lessonId, codeItemId(Phase.WRITE))
            // Both are shown as the editor showed the learner's code: inside the program of the example test.
            val example = write.tests.firstOrNull { it.example } ?: write.tests.first()
            val made = withContext(interpreter) {
                DoneView(mine?.let { codeView(write.mode, it.split('\n'), example) }, codeView(write.mode, write.solution, example))
            }
            doneView = made
            publish()
        }
    }

    private fun codeView(mode: WriteMode, code: List<String>, test: TestCase): CodeView {
        val assembled = programs.assemble(language(), mode, code, test)
        return CodeView(
            source = assembled.source,
            tokens = registry.get(language()).tokenize(assembled.source),
            editableLines = assembled.editableFromLine until assembled.editableFromLine + assembled.editableLineCount,
        )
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
        // A new page starts with nothing marked (the M14 bug).
        solved = null
        session = null
        tested = null
        diagnostics = emptyList()
        rejectedWhy = null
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

    private fun current(): Phase = row?.currentPhase?.let { name -> Phase.entries.firstOrNull { it.name == name } } ?: firstPhase(lesson)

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
            // Predict and Trace are also complete when every item is done, and Fix when its tests
            // have just passed, whatever phase is stored.
            phases = STEPPER.map {
                PhaseTab(it, enabled(it), phaseComplete(it, current(), passed()) || itemsComplete(it) || (it == Phase.FIX && fixPassed))
            },
            shown = shown,
            warmup = if (shown == Phase.WARMUP) warmupUi() else null,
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
            code = if (shown in CODE) codeUi() else null,
            done = if (shown == Phase.DONE) DoneUi(nextLesson, doneView?.yours, doneView?.solution) else null,
            feedback = feedback?.let { FeedbackUi(it.headline, it.why, it.replay != null, retry = shown != Phase.WARMUP) },
            replay = replay,
        )
    }

    private fun codeUi(): CodeUi {
        val made = session?.takeIf { it.phase == shown }
        return CodeUi(
            phase = shown,
            task = if (shown == Phase.FIX) listOf(lesson.fix.story) else lesson.write.prompt,
            example = made?.example,
            frame = made?.frame,
            start = StartCode(serials[shown] ?: 0, texts[shown].orEmpty()),
            diagnostics = diagnostics,
            rejectedWhy = rejectedWhy,
            hint = if (shown == Phase.WRITE) hintUi() else null,
            running = testing,
            result = if (made == null) null else tested?.let { testsUi(made, it) },
            canReset = shown == Phase.FIX,
        )
    }

    private fun testsUi(made: CodeSession, ran: TestedRun): TestsUi {
        val results = ran.report.results.associateBy { it.testId }
        val told = ran.feedback
        val diff = told?.diff
        return TestsUi(
            tests = made.tests.map { test ->
                // An edge test goes by its label alone until it has failed once.
                val hidden = test.edge != null && itemKey(made.phase.name, test.id) !in revealed
                TestRow(test.id, test.edge, if (hidden) null else testName(test), results[test.id]?.passed == true)
            },
            passed = ran.report.passed,
            headline = told?.headline,
            why = told?.why,
            canReplay = told?.replay != null,
            expected = diff?.expected,
            actual = diff?.actual,
            line = diff?.line ?: 0,
            column = diff?.column ?: 0,
            bugWhy = if (ran.report.passed && made.phase == Phase.FIX) lesson.fix.bugWhy else null,
            nextPhaseOpen = enabled(Phase.WRITE),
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
            nextPhaseOpen = enabled(Phase.TRACE),
            solved = solved?.takeIf { view != null },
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
            nextPhaseOpen = enabled(Phase.FIX),
        )
    }

    companion object {
        /** The phases the stepper shows, in order. */
        val STEPPER = listOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE, Phase.FIX, Phase.WRITE)

        /** The phases that are a row of pages with Back and Next. */
        private val PAGED = setOf(Phase.WATCH, Phase.PREDICT, Phase.TRACE)

        /** The phases with the editor. */
        private val CODE = setOf(Phase.FIX, Phase.WRITE)

        /** A pause this long after the last keystroke saves the draft (ARCHITECTURE section 12, Drafts). */
        const val SAVE_DELAY_MILLIS = 500L

        /** What an attempt of Fix or Write is stored under (ARCHITECTURE section 8). */
        internal fun codeItemId(phase: Phase): String = phase.name.lowercase()

        /** Where a lesson starts (ARCHITECTURE section 7.1): at its warm-up, or at Watch when it has none. */
        fun firstPhase(lesson: Lesson): Phase = if (lesson.warmup != null) Phase.WARMUP else Phase.WATCH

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
                    container.interpreterDispatcher, container::grader, container.appScope,
                )
            }
        }
    }
}
