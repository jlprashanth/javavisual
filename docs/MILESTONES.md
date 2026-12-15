# Milestones

Each milestone is one build session with fresh context. Each leaves the app building, installable and runnable. They are done strictly in order unless a milestone says otherwise.

Effort marks: **HIGH** means run the session at high effort; these milestones carry the design risk. **P** milestones produce documents only and should be run with the strongest planning model available, not the builder.

| Phase | Milestones |
|---|---|
| A. Foundation | M0 skeleton · M1 parser · M2 evaluator · M3 loops · M4 first visualizers · M5 editor |
| B. Lesson engine | M6 engine · M7 storage and Watch · M8 Predict and Trace · M9 Fix and Write · M10 hints, warm-up, file mode |
| C. Stages 1 and 2 | M11 J1b · M12, M13 Stage 1 · M14 Stage 2 · **M14b on-device check** · M15 to M17 Stage 2 · **Checkpoint A: use the app for a week** · M18 fixes |
| D. Stages 3 and 4 | P3 · M19 to M21 · P4 · M22, M23 |
| E. Stage 5 | P5 · M24 J5 · M25 visualizers and functions mode · M26 to M29 |
| F. Stages 6 and 7 | P6 · M30 J6 · M31 to M33 · P7 · M34 J7 · **M34b heap graph, built early** · M35, M36 |
| G. Stage 8 | P8 · M37 J8a · M38 J8b · M39 types mode · M40 to M42 |
| H. Stages 9 to 11 | P9 · M43, M44 · M45 · M46, M47 · P10 · M48 · M49 · P11 · M50, M51 · M52 · M53, M54 · **Checkpoint B** |
| I. TypeScript | TS1 to TS8 |

---

## Session protocol (every milestone)

1. Read `CLAUDE.md`, then `docs/PROGRESS.md`, then this milestone's entry, then only the document sections the entry names.
2. Build exactly this milestone. Do not start the next one. Do not "prepare" later milestones beyond what the entry lists.
3. Run the commands under "Done when". All must pass.
4. Append to `docs/PROGRESS.md` (format below).
5. Stop and report: what was built, the test results, anything that differs from the documents, and the acceptance checks for the user to run.

If a document is wrong or contradicts another, do not silently choose. Follow the order of authority (`INTERPRETER_SPEC.md` for trace and interpreter, `LESSON_FORMAT.md` for lesson files, `ARCHITECTURE.md` for everything else), note it in `PROGRESS.md`, and say so in the report.

### `docs/PROGRESS.md` format

Created in M0. One section per finished milestone, newest last:

```
## M3: J2 loops (2026-11-14)
Result: done | done with notes | blocked
Built: one line per notable piece
Tests: gradlew check: N passed
Deviations from the documents: none | list
Trace model changes: none | list (additive only)
Known issues: none | list
Next: M4
```

### Commands (Windows, PowerShell, from the repository root)

```
.\gradlew.bat :trace:test :interp-java:test :lesson:test     # fast, no device
.\gradlew.bat check                                          # everything
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug -PdeviceCheck=true           # "JavaVisual Check" (com.javavisual.app.check): locked, for device checks
.\gradlew.bat :app:installDebug -PunlockAll=true             # the same separate app, every lesson open
.\gradlew.bat :app:installDebug                              # the NORMAL app (the learner's progress): only the user installs it
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices   # confirm the Pixel 6 is connected
adb shell svc power stayon usb                               # before the session's first device step of any kind (adb = the adb.exe above): the screen must not lock
.\gradlew.bat :app:connectedDebugAndroidTest -PdeviceCheck=true   # the on-device check (M14b): installs, runs, removes the CHECK app only
adb shell svc power stayon false                             # after the session's last device step, not between steps
adb shell am start -n com.javavisual.app.check/com.javavisual.app.MainActivity   # the check app
```

**Device checks use only the separate check app.** The normal app (`com.javavisual.app`) holds the learner's real progress. A session never installs it, never starts it, never clears or uninstalls it, and never plays a lesson in it. Every "Acceptance" below that says "fresh install", "install with `-PunlockAll`", "normal build" or "without `-PunlockAll`" means the check app: "fresh" is `adb uninstall com.javavisual.app.check` then `installDebug -PdeviceCheck=true`; "normal build" means the locked check build (`-PdeviceCheck=true`); "with `-PunlockAll=true`" means the check app with every lesson open. Installing one over the other keeps the check app's data. Learner progress must survive every update of the normal app: a Room schema change needs a real migration (`Migration` objects, a schema JSON per version in `app/schemas`, a test that opens the old schema and checks the data), never `fallbackToDestructiveMigration`.

"Done when" always includes: `.\gradlew.bat check :app:assembleDebug` succeeds with no failing tests. It is not repeated in each entry.

**Every acceptance, from M15 on, also includes the on-device check (M14b).** The session runs it on the Pixel 6, after `adb shell svc power stayon usb` and before `adb shell svc power stayon false`: `.\gradlew.bat :app:connectedDebugAndroidTest -PdeviceCheck=true`. It must report 0 differences. Any difference is listed in `PROGRESS.md` and in the report, with the program, the JDK's answer and the phone's; a session never hides, skips, or edits an expectation or the JDK data, and adds no exception. Default (user decision 2026-11-26): fix the interpreter so the phone matches the JDK, add a test for the fix, and log it in `PROGRESS.md`. If the fix would be bigger than the milestone, stop and report it instead.

---

# Phase A: Foundation

## M0: Project skeleton

**Scope.** An empty app with the final module structure.

**Create.**
- Gradle wrapper: copy `gradlew`, `gradlew.bat` and `gradle/wrapper/*` from `C:\Users\Prashanth\AndroidStudioProjects\FWFS` (Gradle 9.6.0). `local.properties` with `sdk.dir` pointing at `%LOCALAPPDATA%\Android\Sdk` (git-ignored).
- `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml` with every version from `ARCHITECTURE.md` section 2. Resolve the "resolved in M0" entries (Room, KSP, Navigation Compose, serialization, immutable collections, coroutines) to concrete versions and prove them with a build.
- Modules `:trace`, `:interp-java`, `:lesson` (Kotlin/JVM, each with one placeholder class and one passing test) and `:app`.
- `:app`: `JavaVisualApp`, `MainActivity`, `ui/theme/*` (light and dark schemes), `ui/nav/Routes.kt`, `AppNavHost.kt` with a bottom bar: **Learn** (text "No lessons yet") and **Lab** (text "Lab"). Room and KSP plugins applied with an empty `AppDatabase` holding only `SettingEntity`.
- `.gitignore`, `docs/PROGRESS.md`.

**Read.** `ARCHITECTURE.md` sections 2 to 4.

**Acceptance (Pixel 6).**
1. The app installs and opens on `Medium_Phone`. Two tabs, Learn and Lab, switch.
2. Switching the Pixel 6 between light and dark theme changes the app's colors.
3. `adb shell dumpsys package com.javavisual.app | findstr permission` shows no `INTERNET`.

## M1: Trace model, lexer, feature scanner, parser · HIGH

**Scope.** The frozen contracts, and reading Java source for levels J1a and J2. Nothing executes yet.

**Create.**
- `:trace`: every file of `INTERPRETER_SPEC.md` sections 2 and 3, including the reserved types of section 3.7 and `viz/VizSpec.kt` (`VISUALIZERS.md` section 16). `Show.kt` with tests.
- `:interp-java`: `lex/*`, `feature/*` (the complete registry of section 8.3, with every feature above J1a in the not-yet list), `ast/Nodes.kt`, `parse/*` for the J1a and J2 grammar, `JavaRuntime` with `tokenize`, `editorProfile`, and `check` returning `SYNTAX` and `UNSUPPORTED` diagnostics only. `run` returns `Rejected` with one `UNSUPPORTED` diagnostic named `running programs` for now.
- Test sources: `JdkNamesGenerator` and the two generated resource files; `CatalogParser` (reads `docs/catalog/*.md`); `LexerTest`, `ParserTest` (every J1a and J2 catalog program parses), `FeatureScannerTest`.
- `:app`: `lang/Languages.kt`, `ArchitectureTest`. Lab: a plain multi-line text field (temporary), a **Check** button, and `DiagnosticsList`.

**Read.** `INTERPRETER_SPEC.md` sections 1 to 3, 6 (J1a, J2), 8, 9.1, 11.

**Done when.** Catalog cases TC-E01 to TC-E05 and TC-U01 to TC-U15 except TC-U13 pass.

**Acceptance (Pixel 6, Lab).**
1. Type `int x = 5` inside `main` with no semicolon, press Check: one message, "Missing ';' at the end of this statement.", pointing at that line.
2. Paste a program that uses `Scanner`: "Not supported yet: Scanner (keyboard input)." with the line "This is not a mistake in your code."
3. Add a second method next to `main`: "Not supported yet: methods other than main."
4. A correct `println` program: "No problems found."

## M2: J1a evaluator, checker, narration, first player · HIGH

**Scope.** Programs without loops run and can be stepped forward and backward.

**Create.**
- `:interp-java`: `check/*` for J1a (types, scopes, definite assignment, every J1a error code), `eval/*`, `narrate/Narrator.kt`, `lib/Format.kt`, `harness/Assembler.kt` for `BODY` and `FILE`. `run` now executes.
- Tests: `DifferentialRunner`, `CatalogTest` with `IMPLEMENTED_LEVELS = {J1a}`, `NarratorTest` (rows N01 to N20, N26, N27, N31 of section 5), `MessagesTest`.
- `:app`: `run/InterpreterDispatcher.kt`; `ui/player/*` (`PlayerState`, `PlayerScaffold`, `CodePane`, `NarrationBar`, `Transport`, `VariablesPanel`, `OutputPane`); Lab gets a **Run** button that opens the player.

**Read.** `INTERPRETER_SPEC.md` sections 4, 5, 6 (J1a), 7, 8.2, 9, 10; `VISUALIZERS.md` sections 1 to 3.

**Done when.** Every J1a catalog case passes, including TC-U13.

**Acceptance (Pixel 6, Lab).**
1. Run the program of TC-A05 (`docs/catalog/J1a.md`). The counter reads `1 / 8` at the start. Stepping forward, `i` becomes 6 one step before `a` appears.
2. Step back from the last step to the first: every value returns to what it was.
3. The narration line changes at every step and always fits in two lines.
4. Run TC-X00: the output shows `before`, the narration ends with "Nobody caught ArithmeticException. The program stops.", and a banner says the program crashed.
5. A program with a `for` loop: "Not supported yet: for loop."

## M3: J2 loops · HIGH

**Scope.** All loop forms, `break`, `continue`, labels, loop positions, step limit.

**Create or change.** Evaluator and checker for J2; `Frame.loops` filled; `Limits` enforced; narration rows N13, N14, N18; `IMPLEMENTED_LEVELS += J2`; remove the J2 names from the not-yet list. Player: a banner for `LimitHit` ("Stopped after 20,000 steps. This loop does not end.").

**Read.** `INTERPRETER_SPEC.md` sections 3.2, 4.2, 4.8, 6 (J2).

**Done when.** Every J2 catalog case passes.

**Acceptance (Pixel 6, Lab).**
1. Run TC-C09 (triangle). The variables panel shows `j` in a box inside the box of `i`; when the inner loop ends, the `j` box disappears.
2. Run TC-C12 (labeled break): the output is `1 2 3 2` and the narration at the break says "break outer leaves both loops."
3. A `while` loop whose counter never changes: the run stops with the limit banner instead of hanging. The app stays responsive.
4. Stepping backward through a nested loop restores `i`, `j` and the output exactly.

## M4: First visualizers

**Scope.** Iteration table, two-counter grid, character grid, and automatic selection in the Lab.

**Create.** `trace/viz/VizAutoSelect.kt` (all twelve rules) with `VizAutoSelectTest`; `ui/viz/VizHost.kt`, `IterationTableViz.kt`, `CounterGridViz.kt`, `CharGridViz.kt` (display and compare modes), each with a JVM-tested index builder; tabs in `PlayerScaffold`.

**Read.** `VISUALIZERS.md` sections 1, 2, 4, 5, 6, 16, 17.

**Acceptance (Pixel 6, Lab).**
1. Run TC-C09. A **Grid** tab appears. Stepping fills cells in a triangle, numbered 1 to 10; the chips show `i` and `j` with the condition filled in.
2. The **Output** tab shows the stars in a grid. The `·` toggle shows spaces as dots and marks line ends. Run TC-C19 to see leading spaces as dots.
3. Run TC-C01 (single loop). A **Table** tab shows one row per round, growing as you step and shrinking as you step back.
4. Both themes: every cell and label is readable.

## M5: Code editor · HIGH

**Scope.** The real editor, used by the Lab now and by lessons later.

**Create.** `ui/editor/*` (`CodeEditor`, `EditorState`, `SymbolRow`, `Highlight`, `Indent`), `ui/theme/CodeColors.kt`; replace the Lab's temporary text field. `IndentTest`, `EditorStateTest` on the JVM.

**Read.** `ARCHITECTURE.md` section 12.

**Acceptance (Pixel 6, Lab).**
1. With the keyboard open, a row of keys sits directly above it, starting `Tab { } ( ) [ ] ; " < > =`. Tapping a key inserts that character at the cursor.
2. Type `if (x > 1) {` and press Enter: the new line is indented one level. Type `}` on an empty indented line: it moves left one level.
3. Keywords, numbers, strings and comments have different colors in light and in dark theme.
4. Leave out a semicolon and press Check: the spot is underlined; tapping the message moves the cursor to that line.
5. Undo and redo keys step through edits.
6. A long line scrolls sideways instead of wrapping. Line numbers stay aligned.

---

# Phase B: Lesson engine

## M6: Lesson engine and the example lesson · HIGH

**Scope.** Everything about lessons that needs no UI.

**Create.**
- `:lesson`: `model/*`, `load/LessonJson.kt`, `engine/Programs.kt`, `StepFinder.kt`, `Derive.kt`, `Normalize.kt`, `Grader.kt`, `Divergence.kt`, `Misconceptions.kt`, `Feedback.kt`, `validate/LessonValidator.kt`, and a test for each (`ARCHITECTURE.md` section 14).
- Assets: `feedback/generic_java.json` (every id of `LESSON_FORMAT.md` section 10); `lessons/java/s02/java-s02-l15.json` copied exactly from `LESSON_FORMAT.md` section 13; `lessons/java/s02/java-s02-l12.json` written to the Day 24 specification in `CURRICULUM.md` (without a `warmup`, since it is first in the course for now); `lessons/java/course.json` listing only those two.
- `LessonAssetsTest` with the differential check.
- `:app`: `data/repo/LessonRepository.kt`; the Learn tab lists the two lessons by day and title (not yet tappable).

**Read.** `LESSON_FORMAT.md` (all); `ARCHITECTURE.md` sections 5.3, 6, 7.4, 14; `CURRICULUM.md` Day 24 and Day 27.

**Done when.** `GraderTest` proves on the example lesson: each of the five mutants is recognised and returns its `why`; a correct solution passes all five tests; an endless loop yields `infinite-loop`; `Scanner` code yields a rejected report with an `UNSUPPORTED` diagnostic; a wrong trace cell reports the right row.

**Acceptance.**
1. Pixel 6: Learn shows "Day 24 · A loop inside a loop" and "Day 27 · The inner limit can be the outer counter".
2. At a terminal: in `java-s02-l15.json` change the first wrong answer of `p1` to `1\n22\n333`, run `.\gradlew.bat :lesson:test`. It fails and names rule V30. Undo the change; it passes.

## M7: Storage, Learn screen, lesson shell, Watch

**Create.** `data/db/*` (full schema of `ARCHITECTURE.md` section 8), `data/repo/ProgressRepository.kt`, `LabRepository.kt`, `SettingsRepository.kt`, `di/AppContainer.kt`; `BuildConfig.UNLOCK_ALL` from `-PunlockAll`; `ui/learn/*`; `ui/lesson/LessonScreen.kt`, `LessonViewModel.kt`, `PhaseStepper.kt`, `phase/WatchPhase.kt`; Lab snippets saved and listed (`SnippetList.kt`). ViewModel tests for lock states.

Also in M7, because Watch is the first screen that shows wrapper lines: **syntax colors and dimmed wrapper lines in `CodePane`**, as decided in `VISUALIZERS.md` section 1. `PlayerState` gets `tokens` and `editableLines` (both with defaults); the factory `playerState(trace, registry, assembled, initialStep)` in `ui/player/PlayerState.kt` fills them in; `CodePane` takes both; the Lab and Watch build their `PlayerState` with the factory. `PlayerScaffold`'s signature does not change. `PlayerTest`: the tokens are those of the trace's source; `editableLines` of a `body` program are its `code` lines; without `assembled` nothing is dimmed.

**Read.** `ARCHITECTURE.md` sections 5.4, 7 to 10; `VISUALIZERS.md` section 1.

**Acceptance (Pixel 6).**
1. Fresh install: Day 24 is open, Day 27 shows a lock and does not open when tapped.
2. Open Day 24. The phase stepper shows Watch, Predict, Trace, Fix, Write; only Watch is enabled.
3. Step through each segment to its end. Notes appear at their steps. After the last segment the takeaways appear and Watch is marked complete.
4. Close the app completely and reopen: Day 24 is "in progress" and Watch is still complete.
5. Install the check app with `-PunlockAll=true`: Day 27 opens. Install the locked check app (`-PdeviceCheck=true`) over it: locked again, progress kept.
6. Lab: write a snippet, close the app, reopen: the snippet is still there.
7. Day 24, Watch: the code has the editor's colors in both themes. The two lines above the lesson's code and the two closing braces below it are dimmed. Lab, Run: the code is colored and no line is dimmed.

## M8: Predict and Trace

**Create.** `phase/PredictPhase.kt` (choice, text and grid input; `CharGridViz` input mode), `phase/TracePhase.kt`, `feedback/FeedbackSheet.kt`, `feedback/ReplayOverlay.kt`; attempts and item progress saved. A replay's `PlayerState` is built with `playerState(...)` and the item's assembled program, so replays have colors and dimmed wrapper lines too.

**Read.** `ARCHITECTURE.md` sections 6.3, 6.4; `LESSON_FORMAT.md` sections 6, 7; `VISUALIZERS.md` sections 1 (the table under CodePane) and 6.

**Acceptance (Pixel 6, `-PunlockAll=true`, Day 27).**
1. Predict 1: choose `1 / 12 / 123`. A sheet explains "That would be print(j)..." and offers a replay. The replay opens on the step that prints the second `2`; back and forward work; closing returns to the question.
2. Choose the right answer: the item is marked done and the next appears.
3. Predict 3 uses a grid you type into, with the dots toggle. Entering the triangle without the empty first line shows the explanation about row 1.
4. Trace table: row 1 is already filled. Enter a wrong `j` in row 3 and submit: "Row 3, column j is not right.", the reminder for `j`, and a replay at that row's step. No correct value is printed in the message.
5. All cells right: the phase completes and Fix becomes enabled.

## M9: Fix and Write · HIGH

**Create.** `phase/FixPhase.kt`, `phase/WritePhase.kt` (`body` mode), `phase/DonePhase.kt` (plain "Lesson passed" and a next-lesson button), `feedback/TestResultsList.kt`, `feedback/DiagnosticsList.kt` used in lessons; drafts; the failed-run counter; marking a lesson `PASSED` and unlocking the next. ViewModel tests for gating.

Also in M9, because Write is where a mutant's `why` first reaches the learner: **two-line mutants** (`LESSON_FORMAT.md` section 9.3). `Mutant.also` in `model/Lesson.kt` (optional, an edit with `line`, `find`, `replace`); `Misconceptions.mutate` applies both edits to the unchanged solution; rule V34 as now written; tests in `MisconceptionsTest`, `LessonValidatorTest` and `LessonJsonTest`. Then add `limits-swapped` and `println-in-inner-loop` to `java-s02-l12.json` (`CURRICULUM.md` Day 24) with a `GraderTest` case for each. The example lesson does not change.

Every player of learner code (the first run of the buggy code, a test's run, a replay) is built with `playerState(...)` and `runtime.assemble(mode, code, test.given, test.driver)` for the test shown, so the wrapper and the `given` lines are dimmed as in the editor.

**Read.** `ARCHITECTURE.md` sections 6.5, 7, 12; `LESSON_FORMAT.md` sections 8, 9; `VISUALIZERS.md` section 1 (the table under CodePane).

**Acceptance (Pixel 6, Day 27 unless stated).**
1. Fix: **Run** shows expected and actual output stacked, first difference outlined, and the buggy run can be stepped. Change `j = i; j <= n` to `j = 1; j <= i`, run tests: all pass and the one-line explanation of the bug appears.
2. Write: the wrapper and `int n = 3;` are shown dimmed and cannot be edited; the editable area is empty.
3. Type the solution but with `j <= n`: tests fail; the message is "Every row shows all n numbers. The inner limit must be i, the row number." and a replay opens on your own code at the first wrong character.
4. Make the inner loop endless (remove `j++`): the message says the condition never becomes false; the app does not hang.
5. Use `Scanner`: the "Not supported yet" banner appears with "This is not a mistake in your code." and no failed run is counted.
6. Edge tests are listed by label only until one fails; then its input is shown.
7. Leave the lesson mid-edit and return: your code is still there.
8. Correct solution: "Lesson passed". In the locked check build, passing Day 24 unlocks Day 27 on the Learn screen.
9. There is no skip control anywhere in the lesson.

## M10: Hints, warm-up, file mode, settings

**Create.** `engine/Hints.kt` with `HintsTest`; `feedback/HintSheet.kt`; the rejected-program rules wired into `Grader.explain` (`TestReport.rejectedIn` and `rejectedTest`, `ARCHITECTURE.md` section 5.3), with a `GraderTest` case for `input-variable-missing`; `PlayerScaffold` `hideSource`; `phase/WarmupPhase.kt` with the review replay; `harness/InputOverrides.kt` and `H001` in `:interp-java`; `WritePhase` and `FixPhase` support for `file` mode; `DonePhase` shows the reference solution beside the learner's code; `ui/settings/*`.

**Read.** `ARCHITECTURE.md` sections 5.3, 6.6, 6.7, 8 (setting keys); `INTERPRETER_SPEC.md` section 10.1; `LESSON_FORMAT.md` sections 4, 9.

**Done when.** Unit tests cover `inputOverrides` (value replaced; missing variable gives `H001`). File mode is checked on the Pixel 6 in M13, when the first file-mode lesson exists.

**Acceptance (Pixel 6).**
1. Day 27 Write: the Hint button says how many failed runs remain. After 3 failed runs it shows hint 1; after 5, hint 2; after 7, "Watch a correct run", which plays the solution on the test you are failing with the source and narration hidden and the grid and output visible.
2. The solution text is not visible anywhere before passing. After passing, the Done screen shows it next to your code.
3. Open Day 27 fresh (pass Day 24 first or use `-PunlockAll`): it starts with a warm-up question taken from Day 24. Answer wrongly: the explanation and replay appear, then Day 24's first watch segment plays, then Day 27's Watch begins. Answer correctly on another install: it goes straight to Watch.
4. Settings: theme switches at once among system, light, dark; editor font size changes the editor; "dots by default" changes the character grid's starting state.

---

# Phase C: Stages 1 and 2

## M11: J1b interpreter level

**Scope.** `byte`, `short`, `float`, wrapper types, `Math`, the four `String` methods of J1b, `NumberFormatException`. `lib/WrapperLib.kt`, `lib/MathLib.kt`, `lib/StringLib.kt` (J1b part). `IMPLEMENTED_LEVELS += J1b`.

**Read.** `INTERPRETER_SPEC.md` sections 6 (J1b), 7.

**Done when.** TC-A09, A15, A16, A21 pass.

**Acceptance (Pixel 6, Lab).** Run TC-A15: the output starts `true`, `false`, `true`. Run TC-A21: a `byte` at 127 becomes -128.

## Content milestones: the rules (M12 to M17 and every later lesson batch)

- Write each lesson file to its specification in `CURRICULUM.md` (or `docs/curriculum/stage-NN.md`) and to the quality bar in `LESSON_FORMAT.md` section 12. Reread the example lesson first.
- Add each finished lesson to `course.json` in order.
- `.\gradlew.bat :lesson:test` must pass: every validator rule, and the differential check against the JDK.
- If a specified test or mutant turns out impossible (for example a mutant that passes every test), change the tests or the mutant, keep the idea, and list the change in `PROGRESS.md`.
- Do not change engine code in a content milestone. If the engine cannot express something a lesson needs, stop and report. The one exception: fixing an on-device JDK mismatch under the standing rule (CLAUDE.md, "The on-device check": fix the interpreter so the phone matches the JDK, add a test, log it in `PROGRESS.md`) is the one engine change a content milestone may make. If that fix would be bigger than the milestone, stop and report instead.
- Acceptance is always: (a) the Learn screen lists the new lessons in order with correct day numbers; (b) the on-device check (M14b) reports 0 differences, with the new lessons included; (c) any extra device checks named in the milestone's own entry, each made in the check app without changing code (a session reports every check it did not make).
- **A content milestone does not play lessons through on the phone** (user decision, 2026-12-10; this replaces the earlier acceptance (b) "the user plays the first new lesson from start to pass on the locked check build" and (c) "with `-PunlockAll=true` the user opens two other new lessons"). The lesson files are checked by the validator (V01 to V40), the JDK differential (V13), the lesson tests (`QualityBarTest` and the stage's own test) and the on-device check; the user meets each lesson as a learner, in the normal app, and reports problems in `docs/FEEDBACK.md`. The Learn list check (a) and the on-device check (b) are the only checks every content milestone must make on the phone. Wherever an entry above (M12 to M17) still says "play Day N to Lesson passed", read it with this rule.

## M12: Stage 1, Days 1 to 6

`course.json` now lists `s01` with these six lessons only; the two Stage 2 development lessons stay on disk but are removed from `course.json` until M16.

**Acceptance.** Fresh install: only Day 1 is open. Play Day 1 to "Lesson passed"; Day 2 unlocks. Then the two spot checks.

## M13: Stage 1, Days 7 to 12

Includes the first `file`-mode lesson (Day 12).

**Acceptance.** As above, plus on Day 12 Write: the editor is completely empty; a whole program must be typed; leaving out the variable `units` gives "The tests need a variable named units declared in main."; a correct program passes all seven tests whatever starting value was typed for `units`.

## M14: Stage 2, Days 13 to 18

**Acceptance.** As above, plus: Day 13's third watch segment (the endless loop) stops by itself at 200 steps with a note; Day 13's Fix phase reports the endless loop with the generic explanation.

## M14b: On-device check (between M14 and M15)

**Why.** Every comparison with the JDK (`CatalogTest`, V13 of `LessonAssetsTest`) runs on the desktop JVM. The app runs on ART, where `Double.toString` and other library calls may differ. This milestone adds a test that runs on the Pixel 6.

**Scope.** No lesson, interpreter or app change.
- `:lesson:generateDeviceCheckData` (desktop): `DeviceCheckGenerator` collects every `run` case of the implemented levels of `docs/catalog` (`CatalogParser.IMPLEMENTED_LEVELS`, now defined in `CatalogParser`, with `SPECIAL_LIMITS`) and every program of every lesson file that `LessonValidator` runs (Watch, Predict, Trace, Fix `code` and `fixed`, Write `solution` and every mutant, each with each test, with the same limits, options and file-mode inputs the app uses), plus the two development lessons. It runs each under the real JDK and writes `lesson/build/devicecheck/devicecheck.json` (source, run limits, stdout, how it ended, exception type and message). A program stopped by a step limit cannot be run by the JDK: its expectation is the desktop interpreter's (`reference: "desktop-interpreter"`); a catalog case marked `differential: no` uses its recorded `stdout`. The 34 catalog cases that must be rejected carry the desktop diagnostics.
- `LessonValidator.CheckedProgram` gained `request` (the exact `RunRequest`) and `Result.limited` (programs stopped by a limit). Additive.
- `app/src/androidTest/.../InterpreterOnDeviceTest` runs each program with the app's own registry on an 8 MB thread (as the app does), compares output, ending, and exception message (not the message of `NullPointerException` and `ClassCastException`: their wording is the interpreter's own, as in `CatalogTest`), lists every mismatch in the failure and in logcat (tag `JavaVisualCheck`), and fails at once unless it runs in `com.javavisual.app.check`. `DeviceCheckData.kt` (the JSON model) is compiled by both the test and the generator.
- Libraries added for the test APK only: `androidx.test:runner` 1.7.0 and `androidx.test.ext:junit` 1.3.0.
- Gradle refuses every `connected*` and `install*AndroidTest` task without `-PdeviceCheck=true` or `-PunlockAll=true`, before any task has run. Connected tests therefore only ever install, run and remove the check app; the learner's app is never touched.
- `check` also compiles the on-device test.

**Done when.** The gate passes, and `.\gradlew.bat :app:connectedDebugAndroidTest -PdeviceCheck=true` has been run on the Pixel 6. Mismatches it finds are listed in `PROGRESS.md` and the report. (Superseded from M15: mismatches are fixed, see the standing rule above.)

**Acceptance (Pixel 6).** `adb shell svc power stayon usb`, run the command, `adb shell svc power stayon false`. Afterwards `adb shell pm list packages | findstr javavisual` shows only `com.javavisual.app`. To see the test catch a difference, change one `stdout` in `lesson\build\devicecheck\devicecheck.json` and run the same command with `-x :lesson:generateDeviceCheckData`: the test fails and names the program.

## M15: Stage 2, Days 19 to 23

## M16: Stage 2, Days 24 to 29 · HIGH

New files: Days 25, 26, 28, 29. Days 24 and 27 already exist: list them again in `course.json`, and give Day 24 its warm-up (from Day 15).

**Acceptance.** As above, plus: Day 27's warm-up is the Day 24 item; every lesson of this batch shows the two-counter grid in Watch.

## M17: Stage 2, Days 30 to 32 · HIGH

Includes the `file`-mode finale (Day 32). After the lessons, play Days 13 to 32 in `-PunlockAll` mode at least through Watch and one Predict item each and fix any text that runs past two lines on screen.

## Checkpoint A: stop and use the app for a week

No building. Install the normal build (`.\gradlew.bat :app:installDebug`, no property) yourself. If the phone still has a normal-ID app from before the check app existed (it holds only verification data), uninstall it once first so progress starts clean; after that never uninstall it again. Keep the separate check app out of your learning.

- Do one lesson a day, at the pace the app is meant for. Do not use the Lab to rehearse the from-scratch problem.
- Keep notes in `docs/FEEDBACK.md` under these headings: **Wrong or confusing feedback** (lesson, what you typed, what it said), **Places I got stuck** (how many runs, which hint helped), **Typing pain** (what was slow on the keyboard), **Visuals** (what was unclear or too small), **Pace** (lessons that took under 15 or over 35 minutes), **Bugs**, **Ideas**.
- The questions this week must answer: Does the replay land on the step where your thinking went wrong? Are the hint thresholds (3, 5, 7) right? Is `body` mode the right amount of typing? Are 20 lessons on loops too many, too few, or right?

Do not continue to M18 until at least seven lessons have been done on seven different days.

## M18: Checkpoint fixes

**Scope.** Exactly the items in `docs/FEEDBACK.md`, most frequent first. Engine or UI changes are allowed here. New features from **Ideas** are listed in `PROGRESS.md` as proposals and not built. If the feedback asks for a change to a non-negotiable (gating, offline, content in JSON), stop and ask.

**Acceptance.** Each feedback item is marked fixed, deferred (with a reason), or declined (with a reason) in `PROGRESS.md`, and the user re-checks the fixed ones.

---

# Phase D: Stages 3 and 4

## P milestones: the rules (P3 to P11)

Documents only. Output: `docs/curriculum/stage-NN.md` with one entry per lesson in exactly the form of the Stage 1 and 2 entries in `CURRICULUM.md`: concept, watch segments, trace table, planted bug, from-scratch problem with mode, example test and edge tests, mutants, warm-up source. For Stage 5 onward, prompts name methods and classes and never give signatures. Every expected output is produced by writing the reference solution and running it with the JDK. Apply what Checkpoint A taught (lesson length, hint use). Also list any interpreter feature a lesson needs that `INTERPRETER_SPEC.md` section 6 does not include, so it can be added to the level before the lessons are written.

Every spec also follows these rules, which M12 to M18 learned the slow way:

- **The quality bar.** Every spec meets `LESSON_FORMAT.md` section 12, including item 11 (every idea the Write needs is practised in the same lesson, in a Predict item, a trace table or the Fix, in a different problem) and item 12 (hint 2 works one example through with real numbers and no code). For each lesson the spec lists the ideas the Write needs and the item that practises each, and gives hint 2's worked example.
- **No repeated Write.** No Write repeats an earlier lesson's Write (see the table of Writes used so far at the end of Stage 2 in `CURRICULUM.md`; each P milestone adds its stage's Writes to it), and no Write takes a problem that `CURRICULUM.md` plans for a later stage. A Write is not new either when a Watch, Predict, Trace or Fix program of its own lesson solves it once the fixed numbers are replaced by the inputs (`QualityBarTest` checks the files).
- **Mutants are run while planning.** Write the reference solution and every mutant to a file and compile and run each against every test with the JDK before putting it in the spec. A mutant must compile, must fail at least one test, must not give the same outputs as another mutant on every test, and must need at most two edits (two lines, `LESSON_FORMAT.md` section 9.3). M12 to M17 each had to change mutants for one of these reasons (for example "stored in an int first" does not compile, "counter starts at 1" gave the same outputs as another mutant, "rotates the other way" needed three edits).
- **Trace columns are variables.** Every trace column is a variable that can be seen at every row of the table (rule V22), or the output line, and a table has 3 to 12 rows. "The condition's result" or "printed or skipped" is not a column: put it in a variable of the program (M14, M15 and M16 each had to).
- **Watch segments stay within 200 steps**, except a segment marked `ends: "limit"` on purpose. Count the steps (an inner loop multiplies them) before choosing the numbers: M14 had to change a divisor search from 91 to 21.
- **Warm-up sources are unused.** No two lessons of the course use the same warm-up item (`LessonAssetsTest`). Name an item no other lesson uses, and mark another item of the source lesson `warmupOk: true` if none is left (`LESSON_FORMAT.md` section 4).
- **Length.** Aim at about 20 minutes a lesson (Checkpoint A, Pace): 2 or 3 Watch segments and 2 or 3 Predict items, and more only where item 11 needs the practice.
- **Write prompt lines are at most 50 characters** and at most 4 lines (`QualityBarTest`), because a longer line runs to a second line on the phone.

## P3: Stage 3 specification (18 lessons) · P

## M19: Stage 3, Days 33 to 38 · HIGH
## M20: Stage 3, Days 39 to 44 · HIGH
## M21: Stage 3, Days 45 to 50 · HIGH

Content rules apply. No new interpreter features. Extra acceptance for each: in Watch, the character grid with dots on shows every leading space; predict items for patterns use grid input. The session checks this on the Pixel 6, in the check app only and without changing code: one Watch segment with leading spaces (dots on, every leading space shown) and one grid-input Predict item with the keyboard open (the grid shows every row of the answer). It reports which segment and item it used, and everything it did not check. It does not play the lessons through (content-milestone rules above).

## P4: Stage 4 specification (12 lessons) · P

## M22: Digit peeling visualizer, and Stage 4, Days 51 to 56

**Create.** `ui/viz/DigitPeelViz.kt` with its index test (`VISUALIZERS.md` section 7), then six lessons.

**Acceptance.** Lab: run TC-C22; a **Digits** tab shows 1234 losing its last digit each round while the reversed number grows. Then the content checks.

## M23: Stage 4, Days 57 to 62

---

# Phase E: Stage 5

## P5: Stage 5 specification (20 lessons) · P

## M24: J5 interpreter level · HIGH

**Scope.** Static methods, overloading, recursion, static fields, call depth limit. `eval/Calls.kt`, `check/Overloads.kt`, `check/Flow.kt` (missing return, unreachable code), frame naming, narration rows N21, N22. `IMPLEMENTED_LEVELS += J5`.

**Read.** `INTERPRETER_SPEC.md` sections 3.2, 4.4, 4.8, 6 (J5), 7, 8.2.

**Done when.** Every J5 catalog case passes.

**Acceptance (Pixel 6, Lab).** Run TC-D09 (factorial): the variables panel lists caller frames underneath; stepping back from the deepest call removes frames one by one. Run TC-D12: the run ends with StackOverflowError, not a hang.

## M25: Stack frames, call tree, and functions mode

**Create.** `ui/viz/StackFramesViz.kt`, `CallTreeViz.kt` with index tests; `Assembler` `FUNCTIONS` mode; `WritePhase` and `FixPhase` for `functions` mode (driver shown read-only below the editable area); `GraderTest` cases for the five driver-line feedback rules of `LESSON_FORMAT.md` section 10 on that lesson (detection is from M6 and the wiring into `explain` from M10; M25 is the first time a driver line exists, so it proves them end to end and changes the engine only if a test fails); one development lesson to exercise it, kept out of `course.json`.

**Read.** `VISUALIZERS.md` sections 8, 9; `INTERPRETER_SPEC.md` section 10.1; `LESSON_FORMAT.md` sections 9.1, 10.

**Acceptance (Pixel 6).**
1. Lab, TC-D09: a **Stack** tab shows frames pushed to depth 6 and popped with return values 1, 2, 6, 24, 120.
2. Lab, TC-D11: a **Calls** tab grows a tree of 15 calls; repeated `fib(2)` nodes share a tint; finished subtrees collapse.
3. Functions mode (development lesson with `-PunlockAll`): write the method as `void` and print the answer: the message says the tests use the returned value and printing is not returning. Leave out `static`: the message says a method called from `main` must be static. Use the wrong number of parameters: the message says so and shows the call.

## M26: Stage 5, Days 63 to 67 · HIGH
## M27: Stage 5, Days 68 to 72 · HIGH
## M28: Stage 5, Days 73 to 77 · HIGH
## M29: Stage 5, Days 78 to 82 · HIGH

Content rules apply. Extra acceptance: no Write prompt in this stage shows a method signature.

---

# Phase F: Stages 6 and 7

## P6: Stage 6 specification (14 lessons) · P

## M30: J6 arrays and indexed boxes · HIGH

**Scope.** Level J6 (`lib/ArraysLib.kt`, `Step.reads` filled for element reads), `ui/viz/IndexedBoxesViz.kt`. `IMPLEMENTED_LEVELS += J6`.

**Read.** `INTERPRETER_SPEC.md` sections 6 (J6), 7; `VISUALIZERS.md` section 10.

**Done when.** Every J6 catalog case passes.

**Acceptance (Pixel 6, Lab).** Run TC-G10 (binary search): a **Boxes** tab shows the array with `lo`, `hi`, `mid` markers moving; the box being compared is outlined. Run TC-G04: after `replace` runs, `data` in `main` still shows `[100, 2, 3]`. Run TC-G05: the marker moves past the last box in the error color at the crash.

## M31: Stage 6, Days 83 to 87
## M32: Stage 6, Days 88 to 92
## M33: Stage 6, Days 93 to 96

## P7: Stage 7 specification (10 lessons) · P

## M34: J7 strings · HIGH

**Scope.** Level J7: the rest of `lib/StringLib.kt`, `BuilderLib.kt`, `Character` methods, `printf` and `String.format`, string identity, strings in `IndexedBoxesViz`. `IMPLEMENTED_LEVELS += J7`.

**Done when.** Every J7 catalog case passes, including TC-E24.

**Acceptance (Pixel 6, Lab).** Run TC-H01: output `true false true false true true`. Run TC-H06: the Boxes tab shows the word as character boxes with `i` moving along it.

## M34b: Heap graph, built early

Added after M34 by the user's decision: Day 98 and Day 100 of Stage 7 need `heapGraph(showStrings)` (`stage-07.md`, "Interpreter features", point 3), so the heap graph is built here and no longer in M39.

**Create.** `ui/viz/HeapGraphViz.kt` with a reachability test (`VISUALIZERS.md` section 11), registered for the `heapGraph` spec (`showStrings` included); the Lab's **Heap** tab for rule 7 of `VizAutoSelect`.

**Read.** `VISUALIZERS.md` section 11.

**Lessons.** Switch Day 11's Watch segment 2 and Predict item p2 to the heap graph with `showStrings`, as CURRICULUM specifies (they are `charGrid` only until now; see the M13 note in `PROGRESS.md`). Days 98 and 100 name `heapGraph(showStrings)` and are built in M35 on top of this.

**Done when.** `:app` tests of the graph builder pass on the JVM: reachability, `==` on two `Integer` of 128 giving two cards and `equals` the same value, a String result that is the same object (M34 identity rule) drawing one card.

**Acceptance (Pixel 6).** Day 11 in Watch: both strings and the wrapper objects appear as cards, with `==` on two `Integer` of 128 showing two cards. Lab, TC-O02 (needs J8a, so check it after M37): a **Heap** tab shows `box` and `same` with arrows to one card; inside `replace`, `b` gets an arrow to a new card while `box` keeps the old one; after `replace` returns the new card is greyed. Lab, TC-H01: a **Heap** tab shows the literal Strings as one card and `new String` as another.

## M35: Stage 7, Days 97 to 101
## M36: Stage 7, Days 102 to 106

---

# Phase G: Stage 8

## P8: Stage 8 specification (14 lessons) · P

## M37: J8a classes and objects · HIGH

**Scope.** Level J8a. `New` steps, constructors, instance methods, fields, `private`, `null`, `instanceof`, overriding `toString`/`equals`/`hashCode`. `IMPLEMENTED_LEVELS += J8a`.

**Read.** `INTERPRETER_SPEC.md` sections 4.5, 6 (J8a), 7.

**Done when.** Every J8a catalog case passes.

**Acceptance (Pixel 6, Lab).** Run TC-O02: output `99 99`, `99`, `true`. Run TC-O10: the run ends with NullPointerException and the narration names the variable that was null.

## M38: J8b inheritance and interfaces · HIGH

**Scope.** Level J8b. `IMPLEMENTED_LEVELS += J8b`.

**Done when.** Every J8b catalog case passes.

**Acceptance (Pixel 6, Lab).** Run TC-O04: three lines in the order Base, Derived(int), Derived. Run TC-O12: the first line is `Child v=0`.

## M39: Types mode

The heap graph was built in M34b. M39 keeps only types mode.

**Create.** `Assembler` `TYPES` mode; Write and Fix support for `types` mode; one development lesson outside `course.json`.

**Read.** `LESSON_FORMAT.md` section 9.1.

**Acceptance (Pixel 6).** Lab, TC-O02: a **Heap** tab shows `box` and `same` with arrows to one card; inside `replace`, `b` gets an arrow to a new card while `box` keeps the old one; after `replace` returns the new card is greyed (the graph is M34b's; this is its first check with classes). Types mode: a class with a missing method the driver calls gives the "no method with that name" explanation.

## M40: Stage 8, Days 107 to 111
## M41: Stage 8, Days 112 to 116
## M42: Stage 8, Days 117 to 120

---

# Phase H: Stages 9 to 11

## P9: Stage 9 specification (12 lessons) · P

## M43: J9a collections · HIGH

**Scope.** Level J9a: `lib/CollectionsLib.kt`, `lib/HashTable.kt` (the real bucket model from the start, because iteration order depends on it), `Op` steps, generic type arguments, collections in `IndexedBoxesViz`. `IMPLEMENTED_LEVELS += J9a`.

**Read.** `INTERPRETER_SPEC.md` sections 4.6, 6 (J9a), 7 items 20 to 22.

**Done when.** Every J9a catalog case passes; map and set printing order equals the recorded JDK output.

**Acceptance (Pixel 6, Lab).** Run TC-K07: the set prints `[1, 17, 3, 5]`. Run TC-K02: the run ends with ConcurrentModificationException after printing `[a, c]`.

## M44: J9b hashing internals and ordering · HIGH

**Scope.** Level J9b: `RunOptions.hashSteps`, user `hashCode`/`equals` in tables, resize, `Comparable`, `Comparator`, ordered maps and sets, `PriorityQueue`; lesson `detail: ["hash"]`. `IMPLEMENTED_LEVELS += J9b`.

**Done when.** Every J9b catalog case passes.

## M45: HashMap buckets visualizer

**Create.** `ui/viz/HashBucketsViz.kt` (`VISUALIZERS.md` section 12).

**Acceptance (Pixel 6, Lab).** Run TC-K04: a **Buckets** tab shows `"Aa"` and `"BB"` chained in bucket 0, with the banner walking through hash, index and comparison. Run TC-K05: at the 13th `put` the strip grows from 16 to 32 buckets and entries move.

## M46: Stage 9, Days 121 to 126
## M47: Stage 9, Days 127 to 132

## P10: Stage 10 specification (6 lessons) · P

## M48: J10 exceptions and the unwinding visualizer · HIGH

**Scope.** Level J10 (try/catch/finally, throw, throws, checked-exception checking, `Frame.handlers`, custom exceptions) and `ui/viz/ExceptionUnwindViz.kt`. `IMPLEMENTED_LEVELS += J10`.

**Read.** `INTERPRETER_SPEC.md` sections 4.7, 6 (J10); `VISUALIZERS.md` section 13.

**Done when.** Every J10 catalog case passes.

**Acceptance (Pixel 6, Lab).** Run TC-X04: an **Unwind** tab shows the exception token dropping through `level3` and `level2`, each frame crossed out, and landing in `level1`'s catch. Run TC-X03: output `finally a`, `1`, `2`, `1`.

## M49: Stage 10, Days 133 to 138

## P11: Stage 11 specification (10 lessons) · P

## M50: J11a lambdas · HIGH

**Scope.** Level J11a. `FuncObj`, lambda frames, functional interfaces, anonymous classes, method references, the effectively-final check. `IMPLEMENTED_LEVELS += J11a`.

**Done when.** Every J11a catalog case passes.

## M51: J11b streams and Optional · HIGH

**Scope.** Level J11b: `lib/StreamLib.kt`, `PipeObj`, `Pipe` steps with true laziness and short-circuiting, collectors, `Optional`. `IMPLEMENTED_LEVELS += J11b`.

**Read.** `INTERPRETER_SPEC.md` sections 4.10, 6 (J11b), 7 item 23.

**Done when.** Every J11b catalog case passes; the interleaved output of TC-L04 and TC-L05 matches exactly.

## M52: Stream pipeline visualizer

**Create.** `ui/viz/StreamPipelineViz.kt` (`VISUALIZERS.md` section 14).

**Acceptance (Pixel 6, Lab).** Run TC-L04: a **Pipeline** tab shows one element at a time moving through filter and map; 1 and 3 drop out; 20 and 40 are collected. Run TC-L10: nothing moves until `count()` runs.

## M53: Stage 11, Days 139 to 143
## M54: Stage 11, Days 144 to 148

## Checkpoint B: the Java course is complete

Install a normal build over the existing one (progress is kept). Continue the course from where Checkpoint A left off, one lesson a day. Keep `docs/FEEDBACK.md` going. The TypeScript track can start in parallel; it depends only on phases A and B.

---

# Phase I: TypeScript track

Read `ARCHITECTURE.md` section 15 and `INTERPRETER_SPEC.md` section 3.7 before any of these. Rule for the whole phase: **no change to `:trace`, `:lesson`, the player, existing visualizers, Room or navigation.** If one seems necessary, stop and report it as a design defect.

## TS1: `:interp-ts` core · HIGH

New module with `TsRuntime`: lexer, feature scanner, parser, checker and evaluator for numbers, strings, booleans, `let`/`const`/`var`, operators including `==` and `===`, truthiness, `if`, `switch`, loops, `console.log`, narration. Its own catalog in `docs/catalog-ts/` (written in this milestone from programs run with Node.js if installed) and `CatalogTest`. Not yet registered in the app.

## TS2: functions, closures, objects, arrays · HIGH

Function declarations and expressions, arrow functions, closures (`FuncObj.captured`, `ScopeKind.CLOSURE`), object and array literals, destructuring, spread, `map`/`filter`/`reduce`, classes, `null`/`undefined`, `?.`, `??`, type annotations and interfaces (checked lightly, erased).

## TS3: Plugging in

Register `TsRuntime` in `lang/Languages.kt`. `feedback/generic_typescript.json`. `lessons/typescript/course.json` with one complete lesson (T1). The language switcher on the Learn screen appears.

**Acceptance (Pixel 6).** The Learn screen offers Java and TypeScript. The TypeScript lesson runs all five phases. The Lab can be switched to TypeScript: highlighting and the symbol row follow the language. Java progress is untouched.

## TS4: Async runtime and the event-loop visualizer · HIGH

Promises, `async`/`await`, `setTimeout` on virtual time, microtask and macrotask queues: `Step.async`, `Event.Async`, `PromiseObj`, `FrameState.SUSPENDED` filled exactly as `INTERPRETER_SPEC.md` section 3.7 describes. `ui/viz/EventLoopViz.kt`.

**Acceptance (Pixel 6, Lab).** A program with two `await`s and a `setTimeout`: a **Loop** tab shows the async frame moving to the suspended shelf at each `await`, a resume task entering the microtask queue when the promise settles, and the timer callback waiting in the macrotask queue until the microtasks are done. Stepping backward reverses all of it.

## TS5: TypeScript course specification · P

`docs/curriculum/typescript.md` for lessons T1 to T17, following the P-milestone rules.

## TS6: TypeScript lessons T1 to T9
## TS7: TypeScript lessons T10 to T17

Content rules apply. T17 (built as "TS7, part 2") has one lifted restriction, by the user's decision of 2026-12-15: V36 of `LessonValidator` and `QualityBarTest.withoutFrame` get a rule per language (TypeScript: a top-level `const` or `let` with an initializer, which is what `InputOverrides` reaches), and `TypeScriptLessonsTest` applies a `file` Write's inputs before sending the program to Node.

## TS8: TypeScript driver-line feedback

Added by the user's decision of 2026-12-15 (the phase rule is lifted for this one change). `Misconceptions.kt` gets an **additive per-language mapping** from `tsc`'s codes to the driver-line feedback rules of `LESSON_FORMAT.md` section 10, so that a learner's TypeScript function that is misnamed, takes other parameters, prints instead of returning, or returns another type gets the same specific message as in Java (`no-such-function`, `wrong-parameters`, `prints-instead-of-returns`, `wrong-return-type`, `no-such-method`, `no-such-field`, `wrong-constructor`, `private-member`, `not-a-kind-of`, `input-variable-missing`), in `functions` and `types` mode. Java's mapping (`DRIVER_RULES`, keyed on E-codes) is not changed. Read first: `Misconceptions.rejected`, `ruleFor`, `forLearner`, and the diagnostics `TsRuntime` gives (`TS2304` cannot find name, `TS2554` expected N arguments, `TS2339` property does not exist, `TS2345`, `TS2322`, `TS2351`, `TS2341`...).

**Create/change.** `Misconceptions.kt` (a map per `LanguageId`, chosen from the assembled program's language; no change to the Java path); `GenericFeedback` text for the rules in `feedback/generic_typescript.json` where it is missing; tests: `MisconceptionsTest` cases per code (each program's diagnostic code checked against the real `tsc`), and a `TypeScriptDriverFeedbackTest` that runs a wrong Write of T6, T10 and T11 (a misnamed function, a missing parameter, `console.log` in place of `return`, a wrong return type, a missing method of a class) through `Grader.explain` and expects the rule id and the `{call}`. Where a TypeScript diagnostic has no matching rule, the feedback stays the first diagnostic's message, as now.

**Acceptance (JVM tests).** Each rule above has a TypeScript test; Java's tests pass unchanged. **Acceptance (Pixel 6, check app).** A `functions`-mode Write of T6 to T9: name the function wrongly, then give it no parameter, then print instead of returning; each gets its own sentence with the driver call.
