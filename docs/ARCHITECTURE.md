# Architecture

JavaVisual is an offline Android app. It teaches Java by running the learner's and the lesson's code in an interpreter written in Kotlin and drawing every step. This document fixes the structure. It does not offer alternatives; where a choice existed it has been made.

Related documents: `INTERPRETER_SPEC.md` (trace model, interpreter), `VISUALIZERS.md`, `LESSON_FORMAT.md`, `CURRICULUM.md`, `MILESTONES.md`.

---

## 1. The whole thing in one picture

```
 assets/lessons/java/**.json            learner types code
            |                                   |
            v                                   v
   :lesson  LessonJson  ----->  LanguageRuntime.assemble()      (:trace interface)
            |                                   |
            |                                   v
            |                    :interp-java  JavaRuntime.run()
            |                                   |
            |                                   v
            |                       Trace (immutable, complete)   (:trace model)
            |                                   |
            v                                   v
   :lesson  Grader / Derive / Divergence   :app  Player + Visualizers
            |                                   ^
            v                                   |
   Feedback (why + which step to replay) -------+
            |
            v
   :app  Room (progress, attempts, drafts)  -->  gating
```

Three facts follow from this picture and must stay true:

1. Visualizers and the lesson engine see only the `Trace`. They never see Java syntax trees.
2. A lesson file never contains an answer that the interpreter can compute. Predict answers, trace-table cells and expected test outputs are derived by running code.
3. The only place that knows a concrete language exists is one registry line in `:app`.

---

## 2. Toolchain

Pinned to versions that already build other projects on this machine.

| Item | Value |
|---|---|
| Android Gradle Plugin | 9.5.1 (built-in Kotlin; do not apply `org.jetbrains.kotlin.android`) |
| Gradle wrapper | 9.6.0 |
| Kotlin | 2.2.10 |
| Compose BOM | 2026.02.01, Material 3 |
| `compileSdk` / `targetSdk` / `minSdk` | 37 / 37 / 26 |
| Java source/target for Android and JVM modules | 11 |
| JDK that runs Gradle | 21 (on `PATH`) |
| Lifecycle | 2.11.0; Activity Compose 1.13.0; Core KTX 1.19.1 |
| Room, KSP, Navigation Compose, kotlinx-serialization-json, kotlinx-collections-immutable, kotlinx-coroutines | resolved in M0: newest stable versions compatible with Kotlin 2.2.10, then written into `gradle/libs.versions.toml` and never left floating |
| Tests | JUnit 4.13.2 on the JVM. One instrumented test, `InterpreterOnDeviceTest` (MILESTONES M14b), runs on the Pixel 6 in the check app only; it uses `androidx.test:runner` 1.7.0 and `androidx.test.ext:junit` 1.3.0, test APK only; both approved by the user on 2026-11-26 as test-only libraries |
| Test device | Pixel 6 over USB (1080 x 2400) |

Other decisions:

- Dependency injection is manual: one `AppContainer` object created in `JavaVisualApp`. No Hilt, no Koin.
- Application id and namespace: `com.javavisual.app`. App name: `JavaVisual`.
- Portrait only (`android:screenOrientation="portrait"`). Phone layouts only.
- No `INTERNET` permission in the manifest. This is how "fully offline" is enforced.
- Fonts: `FontFamily.Monospace` for code. No bundled font files.
- All version numbers live in `gradle/libs.versions.toml`.

---

## 3. Modules

```
settings.gradle.kts      include(":trace", ":interp-java", ":lesson", ":app")
```

| Module | Kind | Depends on | Contains |
|---|---|---|---|
| `:trace` | Kotlin/JVM library (`org.jetbrains.kotlin.jvm`) | kotlinx-serialization-json | Language-neutral contracts: `LanguageRuntime`, trace model, diagnostics, `VizSpec`, `VizAutoSelect` |
| `:interp-java` | Kotlin/JVM library | `:trace`, kotlinx-collections-immutable | The Java interpreter. One public class: `JavaRuntime` |
| `:lesson` | Kotlin/JVM library | `:trace`, kotlinx-serialization-json. Tests also use `:interp-java` | Lesson model, JSON loading, validator, grading engine |
| `:app` | Android application | all three | UI, Room, navigation, editor, player, visualizers, assets |

Rules:

- `:trace` and `:lesson` never import anything from `:interp-java` in main sources.
- In `:app`, only `lang/Languages.kt` may import `com.javavisual.interp.java`. `ArchitectureTest` (a JVM unit test in `:app`) scans the source tree and fails if any other file does.
- The three library modules contain no Android imports. Their tests run with `gradlew :trace:test :interp-java:test :lesson:test` in seconds without a device.

---

## 4. Repository layout

```
CLAUDE.md
docs/
  ARCHITECTURE.md  INTERPRETER_SPEC.md  VISUALIZERS.md  LESSON_FORMAT.md
  CURRICULUM.md    MILESTONES.md        PROGRESS.md (written by the builder)
  catalog/         J1a.md ... UNSUPPORTED.md   (interpreter test data)
  curriculum/      stage-03.md ... (lesson specs for later stages, written in the P-milestones)
gradle/libs.versions.toml
settings.gradle.kts  build.gradle.kts  gradle.properties  gradlew  gradlew.bat
trace/src/main/kotlin/com/javavisual/trace/...
trace/src/test/kotlin/com/javavisual/trace/...
interp-java/src/main/kotlin/com/javavisual/interp/java/...
interp-java/src/main/resources/jdk-classes.txt  jdk-members.txt
interp-java/src/test/kotlin/com/javavisual/interp/java/...
lesson/src/main/kotlin/com/javavisual/lesson/...
lesson/src/test/kotlin/com/javavisual/lesson/...
app/src/main/AndroidManifest.xml
app/src/main/kotlin/com/javavisual/app/...
app/src/main/assets/lessons/java/course.json
app/src/main/assets/lessons/java/course-dev.json   (M25: development lessons; added to the course in a -PunlockAll build only)
app/src/main/assets/lessons/java/s01/java-s01-l01.json ...
app/src/main/assets/feedback/generic_java.json
app/src/test/kotlin/com/javavisual/app/...
```

---

## 5. Packages and files

### 5.1 `:trace`: `com.javavisual.trace`

Defined completely in `INTERPRETER_SPEC.md` sections 2 and 3. Files: `Language.kt`, `Diagnostic.kt`, `Trace.kt`, `Values.kt`, `Heap.kt`, `Events.kt`, `Async.kt`, `Show.kt`, `RuntimeRegistry.kt`, `viz/VizSpec.kt`, `viz/VizAutoSelect.kt`. The last two are defined in `VISUALIZERS.md`.

### 5.2 `:interp-java`: `com.javavisual.interp.java`

Defined in `INTERPRETER_SPEC.md` section 11.

### 5.3 `:lesson`: `com.javavisual.lesson`

| File | Contents |
|---|---|
| `model/Course.kt` | `Course`, `StageInfo` (`@Serializable`) |
| `model/Lesson.kt` | `Lesson`, `WatchSegment`, `Program`, `Note`, `StepRef`, `PredictItem`, `Ask`, `WrongAnswer`, `TraceItem`, `Column`, `FixPhase`, `WritePhase`, `TestCase`, `Mutant`, `WarmupRef`. Shapes are in `LESSON_FORMAT.md` |
| `model/Phase.kt` | `enum class Phase { WARMUP, WATCH, PREDICT, TRACE, FIX, WRITE, DONE }` |
| `load/LessonJson.kt` | `object LessonJson { fun parseCourse(text: String): Course; fun parseLesson(text: String): Lesson }`. Strict: unknown keys are errors |
| `engine/Programs.kt` | `class Programs(registry: RuntimeRegistry)`: `fun assemble(language, program: Program): Assembled`, `fun run(language, source, limits, options, overrides): RunResult`. A small in-memory cache keyed by source text |
| `engine/StepFinder.kt` | `fun Trace.find(ref: StepRef): Int?`, `fun Trace.findAll(ref: StepRef): List<Int>` |
| `engine/Derive.kt` | `fun predictAnswer(item, trace): String`, `fun traceTable(item, trace): TraceKey` |
| `engine/Normalize.kt` | Output comparison rules (see 7.4) |
| `engine/Grader.kt` | `gradePredict`, `gradeTrace`, `runTests` |
| `engine/Divergence.kt` | Finds the step where the learner's run first differs from the expected output |
| `engine/Misconceptions.kt` | Mutant matching and the generic rules from `generic_<language>.json` |
| `engine/Feedback.kt` | `Feedback`, `Replay`, `OutputDiff`, `TestReport`, `TestResult` |
| `engine/Hints.kt` | Hint ladder thresholds and hint 3 construction |
| `validate/LessonValidator.kt` | Every rule in `LESSON_FORMAT.md` section 9 |

```kotlin
// engine/Feedback.kt
data class Feedback(
    val headline: String,            // one short sentence: what is wrong
    val why: String?,                // the misconception, when one was identified
    val replay: Replay?,             // what to show
    val diff: OutputDiff?,           // expected vs actual, for output mismatches
    val misconceptionId: String?,    // stored with the attempt
)
data class Replay(val trace: Trace, val stepIndex: Int, val viz: List<VizSpec>, val hideSource: Boolean = false)
data class OutputDiff(val expected: String, val actual: String, val line: Int, val column: Int)

data class TestReport(val rejected: List<Diagnostic>, val results: List<TestResult>) {
    val passed: Boolean get() = rejected.isEmpty() && results.all { it.passed }
}
data class TestResult(val testId: String, val passed: Boolean, val expected: String, val actual: String, val trace: Trace?)

// engine/Grader.kt
class Grader(private val programs: Programs, private val generic: GenericFeedback) {
    fun gradePredict(lesson: Lesson, item: PredictItem, answer: String): Feedback?      // null = correct
    fun gradeTrace(lesson: Lesson, item: TraceItem, cells: List<List<String>>): Feedback?
    fun runTests(lesson: Lesson, mode: WriteMode, code: List<String>, tests: List<TestCase>, reference: List<String>, strictWhitespace: Boolean = false): TestReport
    fun explain(lesson: Lesson, report: TestReport, mutants: List<Mutant>, reference: List<String>, tests: List<TestCase>, strictWhitespace: Boolean = false): Feedback
}
```

`strictWhitespace` is the phase's own field (`fix.strictWhitespace` or `write.strictWhitespace`). The caller passes the same value to both functions.

From M10 a rejected report also says where it was rejected, so that `explain` can tell a driver line from the learner's own lines:

```kotlin
data class TestReport(
    val rejected: List<Diagnostic>,
    val results: List<TestResult>,
    val rejectedIn: Assembled? = null,     // the assembled program the runtime rejected
    val rejectedTest: TestCase? = null,    // the test it was assembled with
)
```

`runTests` fills both when it returns a rejected report. `explain` then calls `Misconceptions.rejected(report.rejected, rejectedIn, rejectedTest)`: when it names a rule (`input-variable-missing` or one of the five driver-line rules), the feedback is `headline` = the diagnostic's message, `why` = the rule's text, `misconceptionId` = the rule's id, no replay. Otherwise the feedback is the first diagnostic's message, as before.

### 5.4 `:app`: `com.javavisual.app`

| Package | Files | Role |
|---|---|---|
| (root) | `JavaVisualApp.kt`, `MainActivity.kt` | Application creates `AppContainer`; single activity, `setContent { JavaVisualTheme { AppNavHost() } }` |
| `di` | `AppContainer.kt` | Builds and holds: `RuntimeRegistry`, `Programs`, `Grader`, `AppDatabase`, repositories, `InterpreterDispatcher` |
| `lang` | `Languages.kt` | `fun buildRegistry() = RuntimeRegistry(listOf(JavaRuntime()))`. The only file that names a concrete runtime |
| `data.db` | `AppDatabase.kt`, `Entities.kt`, `Daos.kt` | Room (section 8) |
| `data.repo` | `LessonRepository.kt`, `ProgressRepository.kt`, `LabRepository.kt`, `SettingsRepository.kt` | Section 9 |
| `run` | `InterpreterDispatcher.kt` | A single-thread executor whose thread has an 8 MB stack, exposed as a `CoroutineDispatcher`. Every `LanguageRuntime.run` call in the app goes through it |
| `ui.theme` | `Theme.kt`, `Color.kt`, `Type.kt`, `CodeColors.kt` | Material 3 light and dark schemes; token colors per `TokenKind` for both themes |
| `ui.nav` | `Routes.kt`, `AppNavHost.kt` | Section 10 |
| `ui.learn` | `LearnScreen.kt`, `LearnViewModel.kt` | Stage and lesson list with lock states |
| `ui.lesson` | `LessonScreen.kt`, `LessonViewModel.kt`, `PhaseStepper.kt` | Hosts the phases |
| `ui.lesson.phase` | `WarmupPhase.kt`, `WatchPhase.kt`, `PredictPhase.kt`, `TracePhase.kt`, `FixPhase.kt`, `WritePhase.kt`, `DonePhase.kt` | One composable per phase |
| `ui.lesson.feedback` | `FeedbackSheet.kt`, `ReplayOverlay.kt`, `HintSheet.kt`, `TestResultsList.kt`, `DiagnosticsList.kt` | Shared feedback UI |
| `ui.lab` | `LabScreen.kt`, `LabViewModel.kt`, `SnippetList.kt` | Free sandbox |
| `ui.player` | `PlayerScaffold.kt`, `PlayerState.kt`, `CodePane.kt`, `NarrationBar.kt`, `Transport.kt`, `OutputPane.kt`, `VariablesPanel.kt` | `VISUALIZERS.md` section 1 |
| `ui.viz` | `VizHost.kt` plus one file per visualizer | `VISUALIZERS.md` |
| `ui.editor` | `CodeEditor.kt`, `EditorState.kt`, `SymbolRow.kt`, `Highlight.kt`, `Indent.kt` | Section 12 |
| `ui.settings` | `SettingsScreen.kt`, `SettingsViewModel.kt` | Theme, editor font size, dots default, play speed |

ViewModels are plain `androidx.lifecycle.ViewModel` classes created with a `viewModelFactory { initializer { ... } }` that reads from `AppContainer`. State is exposed as `StateFlow<UiState>`; screens collect with `collectAsStateWithLifecycle()`. Events go in as method calls. This is the MVVM shape for every screen.

---

## 6. Data flow by use case

### 6.1 Lab: run a snippet

1. `LabViewModel.run()` reads the editor text.
2. On `InterpreterDispatcher`: `runtime.run(RunRequest(source))`.
3. `Rejected`: show `DiagnosticsList`. `UNSUPPORTED` items are drawn in their own style with the fixed line "This is not a mistake in your code. JavaVisual cannot run this yet."
4. `Ran`: `VizAutoSelect.select(trace)` picks visualizers; show `PlayerScaffold` at step 0.

### 6.2 Watch

For each segment: `Programs.assemble` + `run` (cached), then `PlayerScaffold` with the segment's `viz` and `notes`. The segment is complete when the last step has been reached once. The phase is complete when all segments are.

### 6.3 Predict

The correct answer is `Derive.predictAnswer(item, trace)`. On submit, `Grader.gradePredict` returns `null` (correct) or a `Feedback`: the matching `wrong[].why` and its `replay`, or, when the answer matches no authored wrong answer, a replay at the step that produced the first differing character (`ask.kind = output`) or at the step the question is about. `ReplayOverlay` opens on that step. The learner can step both ways, then closes it and tries again.

### 6.4 Trace table

Rows and expected cells come from `Derive.traceTable`. `Grader.gradeTrace` finds the first wrong cell in row-major order. Feedback: headline `Row 3, column j is not right.`, `why` = `columnWhy[column]` if present, replay at that row's step with its narration visible. The correct value is not printed in the feedback; the replay shows it.

### 6.5 Fix and Write

`Grader.runTests`: for each test, assemble learner code and reference code, run both, compare with `Normalize`. Expected output is always the reference program's output. If the learner's program is `Rejected`, the report carries the diagnostics and no results (from M10 also `rejectedIn` and `rejectedTest`, section 5.3).

`Grader.explain` builds the feedback for the first failing test, in this order:

1. **Crash** (`Outcome.Uncaught`): replay at the `Throw` step. `why` from the generic rule for that exception type.
2. **Never ends** (`Outcome.LimitHit(STEPS)`): replay at the start of the third iteration of the loop that was running at the end. Generic rule `infinite-loop`, filled with the loop's condition text.
3. **Wrong output**: find the first position where actual and expected differ. If the learner's output has a character there, replay at the step whose `outLen` first passed that position (the step that printed the wrong character). If the learner's output simply ends early, replay at the last `Condition` step with `result = false`, or the last step if there is none.
4. **Which misconception**: run each mutant on every test (cached). If the learner's normalized outputs on all tests equal a mutant's, `why` = that mutant's text. Otherwise try the generic rules. Otherwise `why = null` and the headline describes the difference (`Line 2, position 3: expected "2", but your code ended the line.`).

Learner-code replays use `VizAutoSelect`, because the lesson's `viz` line numbers do not apply to the learner's code.

A Fix may carry `feedback` (Fix-up B, `LESSON_FORMAT.md` section 8): for a failed run of the kind a generic rule names (steps 1 to 3 and the shape rules of step 4), the entry for that rule gives the `why` in place of the shared sentence and, when it has a `replay`, the step the replay opens on. It is passed to `Grader.explain` as `own`; the Write has no such list (it has mutants).

A program the runtime rejected on a line of the test's `driver` is shown with the diagnostics from `Misconceptions.forLearner`: an `E002` there ("X does not fit into Y without a cast", with the hint "Write (Y) in front") is the learner's return type being wrong, not a cast to write on a line they cannot change, so it says that. The same sentence from several of the test's lines (a method that is missing, called three times) is listed once, at the first of them; on the learner's own lines every diagnostic stays (Fix-up C).

A run counts as a **failed run** when it executed and at least one test failed. Rejected programs do not count.

### 6.6 Hints (Write phase only)

`failedRuns` is stored per lesson. Hint 1 unlocks at 3, hint 2 at 5, hint 3 at 7. The Hint button shows how many more failed runs are needed. Hint 1 and 2 are the lesson's `hints[0]` and `hints[1]`. Hint 3 runs the reference solution on the first currently failing test and opens `ReplayOverlay` with `hideSource = true`: the code pane and narration are replaced by a card saying "Source hidden", while visualizers, variables and output work normally. The solution text is never displayed before the lesson is passed. After passing, the Done phase shows it next to the learner's own code.

### 6.7 Warm-up

Every lesson except the first of the course names one predict item from an earlier lesson (`warmup`). It is asked once. Correct: go to Watch. Wrong: show the feedback and replay as in Predict, then play the source lesson's watch segment named by the item's `review` field to its end, then go to Watch. The result is stored. There is no timer and no retry loop; the warm-up never blocks the lesson.

---

## 7. Lesson state and gating

### 7.1 Order

`WARMUP -> WATCH -> PREDICT -> TRACE -> FIX -> WRITE -> DONE`. A lesson without a warm-up starts at `WATCH`.

### 7.2 Rules

- A lesson is **available** when it is the first lesson of the course or the previous lesson in `course.json` order is `PASSED`. Otherwise it is **locked** and cannot be opened.
- A lesson becomes `PASSED` only when the Write phase passes every test. Nothing else can set it.
- Within a lesson the current phase must be completed to reach the next. Earlier phases of the same lesson can always be reopened. In a `PASSED` lesson every phase is open.
- Unlimited retries everywhere. No skip control exists in any build. No streaks, lives, timers, points or celebration animation. Passing shows a plain "Lesson passed" line and a button to the next lesson.
- **Verification builds.** The Gradle property `-PunlockAll=true` sets `BuildConfig.UNLOCK_ALL = true` for debug builds only. With it, every lesson is treated as available and every phase as open. There is no in-app control for it and release builds ignore the property. It exists so milestone acceptance checks can reach later lessons. A verification build, and any build made with `-PdeviceCheck=true`, is a separate app: application ID `com.javavisual.app.check`, launcher name "JavaVisual Check", its own database. The normal build has the ID `com.javavisual.app` and holds the learner's progress; device checks never touch it. Database changes must keep that progress: a schema change is a Room `Migration` with a test, never a destructive fallback.

### 7.3 Phase completion

| Phase | Complete when |
|---|---|
| WARMUP | answered once (right or wrong, including the review replay) |
| WATCH | every segment stepped to its last step |
| PREDICT | every item answered correctly |
| TRACE | every item has all cells correct |
| FIX | the edited program passes all fix tests |
| WRITE | the program passes all write tests |

### 7.4 Output comparison (`Normalize`)

Two outputs are equal when they match after: removing trailing spaces and tabs from every line, and removing trailing empty lines. Everything else is exact, including leading spaces, inner spaces, case and leading empty lines. A lesson can set `strictWhitespace: true` on a phase to compare raw output.

---

## 8. Room schema

Database `javavisual.db`, version 1, `exportSchema = true` (schemas in `app/schemas`). All times are epoch milliseconds.

```kotlin
@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val state: String,              // "IN_PROGRESS" | "PASSED"
    val currentPhase: String,       // Phase name
    val watchedSegments: String,    // comma-separated segment ids
    val failedWriteRuns: Int,
    val startedAt: Long,
    val passedAt: Long?,
)

@Entity(tableName = "item_progress", primaryKeys = ["lessonId", "phase", "itemId"])
data class ItemProgressEntity(
    val lessonId: String,
    val phase: String,              // "PREDICT" | "TRACE"
    val itemId: String,
    val done: Boolean,
    val attempts: Int,
)

@Entity(tableName = "attempt", indices = [Index("lessonId")])
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonId: String,
    val phase: String,
    val itemId: String,             // item id, or "fix" / "write"
    val at: Long,
    val answer: String,             // the text or code submitted
    val correct: Boolean,
    val misconceptionId: String?,
    val replayStep: Int?,
)

@Entity(tableName = "draft", primaryKeys = ["lessonId", "phase"])
data class DraftEntity(val lessonId: String, val phase: String, val code: String, val updatedAt: Long)

@Entity(tableName = "warmup_result")
data class WarmupResultEntity(
    @PrimaryKey val lessonId: String,
    val sourceLessonId: String,
    val itemId: String,
    val correct: Boolean,
    val at: Long,
)

@Entity(tableName = "lab_snippet")
data class LabSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val language: String,
    val code: String,
    val updatedAt: Long,
)

@Entity(tableName = "setting")
data class SettingEntity(@PrimaryKey val key: String, val value: String)
```

Lock state is never stored; it is computed from `lesson_progress` and `course.json`. A lesson with no row has not been started.

Setting keys: `theme` (`system` | `light` | `dark`), `editorFontSp` (default `14`), `dotsDefault` (`true` | `false`, default `false`), `playSpeed` (`0.5` | `1` | `2`, default `1`), `lastLanguage` (default `java`).

DAOs (`Daos.kt`): `LessonProgressDao`, `ItemProgressDao`, `AttemptDao`, `DraftDao`, `WarmupDao`, `LabSnippetDao`, `SettingDao`. Reads that drive UI return `Flow`; writes are `suspend`.

---

## 9. Repositories

```kotlin
class LessonRepository(assets: AssetManager) {
    suspend fun course(language: LanguageId): Course            // lessons/<language>/course.json, cached
    suspend fun lesson(lessonId: String): Lesson                // cached
    suspend fun genericFeedback(language: LanguageId): GenericFeedback
}

class ProgressRepository(db: AppDatabase, unlockAll: Boolean) {
    fun lessonStates(course: Course): Flow<Map<String, LessonState>>   // LOCKED, AVAILABLE, IN_PROGRESS, PASSED
    fun progress(lessonId: String): Flow<LessonProgressEntity?>
    suspend fun start(lessonId: String, firstPhase: Phase)
    suspend fun setPhase(lessonId: String, phase: Phase)
    suspend fun markSegmentWatched(lessonId: String, segmentId: String)
    suspend fun recordAttempt(attempt: AttemptEntity)
    suspend fun markItemDone(lessonId: String, phase: Phase, itemId: String)
    suspend fun addFailedWriteRun(lessonId: String): Int
    suspend fun markPassed(lessonId: String)
    suspend fun saveWarmup(result: WarmupResultEntity)
    fun draft(lessonId: String, phase: Phase): Flow<String?>
    suspend fun saveDraft(lessonId: String, phase: Phase, code: String)
}

class LabRepository(db: AppDatabase) { /* list, load, save, delete snippets */ }
class SettingsRepository(db: AppDatabase) { /* typed Flow getters and suspend setters per key */ }
```

Lesson ids look like `java-s02-l15` (language, stage, lesson number within the stage). The asset path is derived from the id: `lessons/java/s02/java-s02-l15.json`.

---

## 10. Navigation

Navigation Compose with type-safe routes (`@Serializable` objects and classes in `ui/nav/Routes.kt`).

| Route | Screen | Notes |
|---|---|---|
| `LearnRoute` | `LearnScreen` | Start destination. Bottom bar tab 1 |
| `LessonRoute(lessonId: String)` | `LessonScreen` | No bottom bar. Phases are internal state, not routes |
| `LabRoute` | `LabScreen` | Bottom bar tab 2. Editor and player are two states of the same screen |
| `SettingsRoute` | `SettingsScreen` | Opened from the top bar of Learn |

`ReplayOverlay`, `FeedbackSheet` and `HintSheet` are full-screen dialogs or bottom sheets inside `LessonScreen`, not destinations. System back closes an overlay first, then leaves the lesson (state is already saved).

`LearnScreen` shows one card per stage. A stage card expands to its lessons: `Day 27 · The inner limit can be the outer counter` with a state icon (lock, open circle, half circle, check). The first available unfinished lesson is repeated at the top as "Continue". A language switcher appears in the top bar only when more than one course exists in assets.

---

## 11. Theming

Material 3 with explicit light and dark color schemes (no dynamic color, so both themes are designed, testable and identical across devices). `theme` setting chooses system, light or dark. `CodeColors` maps each `TokenKind` to a color per theme, plus colors for: current line, current span, changed value, read value, error underline, unsupported banner. Every visualizer takes its colors from `MaterialTheme.colorScheme` or `CodeColors`; no hard-coded colors in visualizer files.

Text rule for every string the app shows: short sentences, no paragraph longer than two lines on the 1080-wide Pixel 6 screen. Strings shown by the app shell are in `strings.xml`. Lesson text comes only from lesson JSON; feedback text for generic misconceptions only from `generic_java.json`.

---

## 12. Code editor

`CodeEditor` is a composable built on `BasicTextField(value: TextFieldValue, ...)`.

```kotlin
@Composable
fun CodeEditor(
    state: EditorState,
    profile: EditorProfile,
    tokenize: (String) -> List<Token>,
    diagnostics: List<Diagnostic>,
    header: String,            // read-only lines shown above the editable text (may be empty)
    footer: String,            // read-only lines shown below
    firstLineNumber: Int,      // line number of the first editable line in the assembled program
    indent: Int,               // Assembled.indent: visual left padding in characters
    modifier: Modifier = Modifier,
)
```

Decisions:

- **Layout.** A vertically scrolling column: dimmed read-only header, the editable field, dimmed read-only footer. A line-number gutter on the left uses assembled-program numbers, so numbers in diagnostics and replays match what the learner sees. No soft wrap; the code area scrolls horizontally. The cursor is kept in view. After an edit, an undo or a redo the code also scrolls back to the start of the lines whenever the cursor can be seen from there, so removing a long line never leaves the view shifted.
- **The learner's text is stored without base indentation.** The editable field is drawn with a left padding of `indent` character widths. Diagnostic columns are shifted by `indent` when mapped into the field.
- **Symbol row.** `SymbolRow` sits directly above the keyboard (`Modifier.imePadding()` on the parent column). One horizontally scrollable row: `Tab`, then the snippet keys of `profile.snippetKeys`, then `profile.symbolKeys` in order, then cursor left, cursor right, undo, redo. Each symbol key inserts its text at the cursor through `EditorState.insert`. The first eleven Java keys are `{ } ( ) [ ] ; " < > =`.
- **Snippet keys** (M18). A `SnippetKey(label, text, cursor)` on the profile is a key that inserts a longer piece of code at the cursor, in place of a selection, and puts the cursor `cursor` characters into it. Java has two, labelled `println` and `print`, which insert `System.out.println();` and `System.out.print();` with the cursor between the brackets, so the learner types the argument at once (the two lines every Fix and Write needs, slow to type on a phone). The key's content description is "Insert " followed by the text. `EditorState.insertSnippet` makes each insertion one step of its own for undo, never joined to the typing before or after it, even in the middle of a typing burst. A language with no such keys leaves `snippetKeys` empty and shows only `Tab` and the symbol keys. Added to the Java profile in `JavaRuntime.editorProfile`; the only change to `:trace` is `EditorProfile.snippetKeys` and `SnippetKey` (additive).
- **Indentation** (`Indent.kt`). Enter copies the current line's leading whitespace, and adds one `indentUnit` if the text before the cursor ends with `blockOpen`. Typing `blockClose` on a line that holds only whitespace removes one `indentUnit` first. `Tab` inserts `indentUnit`. No automatic closing brackets or quotes.
- **Highlighting** (`Highlight.kt`). A `VisualTransformation` that builds an `AnnotatedString` from `tokenize(text)` and `CodeColors`. Offsets are unchanged (identity `OffsetMapping`).
- **Keyboard.** `KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Password)`. The password keyboard is the rule, not a fallback: in a password field a keyboard app does not capitalize, correct or suggest, so code is typed exactly as the keys say. Do not use `KeyboardType.Ascii`: with it the Pixel 6 keyboard turned `i` into `I` and `args` into `ARGS`, even with `autoCorrectEnabled = false`. The text stays readable because the field has the `Highlight` transformation above and no password transformation. Known cost on the Pixel 6: no glide typing and no voice input. Other keyboard apps have not been tried.
- **Diagnostics.** A wavy underline on each diagnostic's span and a `DiagnosticsList` under the editor. A span without width (a missing `;`) has nothing to underline: it is marked with a filled box in the error color, as high as the line and two characters wide, where the missing piece belongs, with a thicker wavy line under it. Tapping a list item moves the cursor to that line.
- **Undo.** `EditorState` keeps up to 100 snapshots, one per edit burst (a pause of 500 ms closes a burst).
- **Drafts.** Fix and Write save the text to `draft` 500 ms after the last keystroke and restore it when the phase reopens. The Lab does the same into the open snippet.
- **Pluggable per language.** Everything language-specific comes from `LanguageRuntime.editorProfile` and `LanguageRuntime.tokenize`. `CodeEditor` contains no Java knowledge.

---

## 13. Threading

- `LanguageRuntime.run` and `check` are called only on `InterpreterDispatcher` (one thread, 8 MB stack). ViewModels use `withContext(container.interpreterDispatcher)`.
- `tokenize` runs on the main thread; it must handle a 200-line file in under 2 ms.
- Room uses its own dispatchers. Asset loading uses `Dispatchers.IO`.
- A trace is immutable, so it is passed between threads freely.

---

## 14. Testing strategy

| Layer | Test | Where |
|---|---|---|
| Interpreter | `CatalogTest`: every catalog case of the implemented levels, with checks and differential run | `:interp-java` |
| Interpreter | `NarratorTest` (section 5 examples), `MessagesTest` (one per error code), `FeatureScannerTest` | `:interp-java` |
| Trace | `ShowTest`, `VizAutoSelectTest` | `:trace` |
| Lesson engine | `StepFinderTest`, `DeriveTest`, `NormalizeTest`, `GraderTest`, `DivergenceTest`, `MisconceptionsTest`, `HintsTest` using the example lesson | `:lesson` |
| Content | `LessonAssetsTest`: loads `course.json` and every lesson file from `app/src/main/assets`, runs `LessonValidator`, and differential-checks every program | `:lesson` |
| App | `ArchitectureTest` (import rule), ViewModel tests with fake repositories for gating and hint thresholds | `:app` |

`gradlew check` runs all of them. A lesson file that breaks a validator rule fails the build.

UI is verified by hand on the Pixel 6 using the acceptance checks in `MILESTONES.md`.

---

## 15. TypeScript: how the second language plugs in

v1 contains no TypeScript code. This section is the contract that keeps it a pure addition.

### 15.1 What already exists for it

| Need | Already in place |
|---|---|
| A runtime interface | `LanguageRuntime` in `:trace`. The app talks to nothing else |
| A language id | `LanguageId.TYPESCRIPT` |
| A neutral trace | `Trace`, `Step`, `Frame`, `Scope`, `Value`, `HeapObject`, `Event` carry no Java concepts |
| Values Java does not have | `Value.Undefined`; `Prim.typeName = "number"` needs no model change |
| Closures | `FuncObj.captured`, `ScopeKind.CLOSURE`, `ScopeKind.MODULE` |
| Promises | `PromiseObj`, `PromiseState` |
| The event loop | `Step.async: AsyncState?` with `suspended` frames, `microtasks`, `macrotasks`, `phase`; `QueuedTask`; `Event.Async`; `FrameState.SUSPENDED` |
| Per-language editor | `EditorProfile` and `tokenize()` on the runtime |
| Per-language lessons | `language` field in every lesson and in `course.json`; assets under `lessons/<language>/` |
| Per-language feedback text | `feedback/generic_<language>.json` |
| Program assembly | `assemble(mode, ...)` is implemented by each runtime; `WriteMode` names are neutral |

### 15.2 What the TypeScript track adds

1. A module `:interp-ts`, package `com.javavisual.interp.ts`, with one public class `TsRuntime : LanguageRuntime`. Same internal layout as `:interp-java` (`lex`, `feature`, `ast`, `parse`, `check`, `eval`, `lib`, `narrate`, `harness`).
2. One changed line in `lang/Languages.kt`: `RuntimeRegistry(listOf(JavaRuntime(), TsRuntime()))`.
3. Assets: `lessons/typescript/course.json`, lesson files, `feedback/generic_typescript.json`.
4. One visualizer file, `ui/viz/EventLoopViz.kt`, and its `VizSpec.EventLoop` (already declared, see `VISUALIZERS.md` section 13). `VizAutoSelect` already selects it when any step has `async != null`.
5. Its own catalog under `docs/catalog-ts/` in the same format, run by a `CatalogTest` in `:interp-ts`. The differential oracle is Node.js at test time, if installed; otherwise recorded outputs only.

Nothing in `:trace`, `:lesson`, the player, the other visualizers, Room or navigation changes. If a TypeScript milestone finds it must change one of those, that is a design defect to report, not something to patch around.

### 15.3 Runtime rules `TsRuntime` implements (not Java's)

- One numeric type: IEEE double. `Prim("number", ...)`. No integer division, no overflow wrap.
- `==` with coercion versus `===`; truthiness of `0`, `""`, `null`, `undefined`, `NaN`.
- `let` and `const` are block scoped with a temporal dead zone (`Value.Unset` until the declaration runs); `var` is function scoped and hoisted (`Value.Undefined` from frame start).
- Functions are values. A closure keeps its defining scope alive: the `FuncObj` lists captured variables and frames show a `CLOSURE` scope.
- Objects and arrays are `RecordObj` and `ArrayObj`. Type annotations, interfaces and type aliases are checked lightly and erased.
- `async` functions, `await`, `Promise` (`then`, `catch`, `resolve`, `reject`, `all`), `setTimeout`: driven by the event-loop model of `INTERPRETER_SPEC.md` section 3.7. Time is virtual: timers fire in order of delay, with no real waiting.
- Output is `console.log`.

### 15.4 The TypeScript course

A delta course: it assumes the Java course is finished, teaches only what differs, and adds async/await for Playwright. It uses the same five phases, the same gating and the same visualizers plus the event loop. Its lesson list is in `CURRICULUM.md`.

---

## 16. Invariants

A milestone that would break one of these stops and reports instead.

1. No network permission, no account, no analytics.
2. No lesson text or answer in Kotlin source.
3. No skip control in any build. `PASSED` is set only by the Write phase passing every test.
4. Every visualizer is a pure function of `(trace, stepIndex, spec)`; none keeps history of its own.
5. `:trace` changes are additive only and are logged in `PROGRESS.md`.
6. Only `lang/Languages.kt` names a concrete language runtime.
7. Unsupported code is always reported as unsupported, by name, never as a wrong answer.
