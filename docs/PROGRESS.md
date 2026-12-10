# Progress

One section per finished milestone, newest last.

## M0: Project skeleton (2026-11-11)
Result: done with notes
Built:
- Gradle wrapper (9.6.0) copied from FWFS; `local.properties` (git-ignored) with `sdk.dir`.
- `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`.
- Modules `:trace`, `:interp-java`, `:lesson`: one placeholder object and one passing test each.
- `:app`: `JavaVisualApp`, `MainActivity`, `ui/theme/*` (light and dark), `ui/nav/Routes.kt`, `AppNavHost.kt` (bottom bar: Learn "No lessons yet", Lab "Lab"), empty `AppDatabase` with only `SettingEntity` (schema exported to `app/schemas`).
- `.gitignore`, and `.gitattributes` (LF for everything except `.bat/.cmd/.ps1`, so catalog and lesson data read the same on every machine).
- Versions resolved in M0 (written to `libs.versions.toml`): Room 2.8.5, KSP 2.3.13, Navigation Compose 2.10.2, kotlinx-serialization-json 1.9.0, kotlinx-collections-immutable 0.4.0, kotlinx-coroutines 1.10.2.
Tests: `gradlew check :app:assembleDebug`: 3 passed (one placeholder test per library module), build successful. Merged debug manifest has no `INTERNET` permission.
Deviations from the documents:
- ARCHITECTURE.md section 2 says "newest stable compatible with Kotlin 2.2.10". The newest serialization (1.12.0) and coroutines (1.11.0) are built with Kotlin 2.4 and fail to compile ("binary version of its metadata is 2.4.0, expected 2.2.0"). Used the newest line that compiles: serialization 1.9.0, coroutines 1.10.2. Collections-immutable pinned to 0.4.0 (not tested against 0.5.x).
- Activity theme is `@android:style/Theme.Material.NoActionBar` (via `Theme.JavaVisual` in `res/values/themes.xml`), because DayNight device themes need API 29 and lint fails at minSdk 26. Compose draws all colors.
- Added `kotlin-serialization` plugin to `:app` and library modules (needed for `@Serializable` routes and later JSON).
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-11): the test device is the user's Pixel 6 over USB, not the `Medium_Phone` emulator. Items 1 and 2 PASSED on the Pixel 6, reported by the user: the app installs and opens, the Learn and Lab tabs switch, light/dark theme changes the colors. Item 3 (`adb shell dumpsys package com.javavisual.app | findstr permission` shows no `INTERNET`) has not been run on the device; the merged debug manifest has no `INTERNET`, and from M1 `ArchitectureTest` fails the build if the source manifest asks for it.
- Lint warnings (not failures): portrait lock, `allowBackup`, no launcher icon.
Next: M1

## M1: Trace model, lexer, feature scanner, parser (2026-11-11)
Result: done with notes
Built:
- `:trace`: `Language.kt`, `Diagnostic.kt`, `Trace.kt`, `Values.kt`, `Heap.kt`, `Events.kt`, `Async.kt` (reserved TypeScript types), `Show.kt` (`Value.show`, `Event.brief`), `RuntimeRegistry.kt`, `viz/VizSpec.kt` (all twelve specs). Tests: `ShowTest`, `ModelTest`. M0 placeholders removed.
- `:interp-java` `lex/`: `JavaToken.kt`, `Lexer.kt` (every Java keyword and operator, never throws, also backs `tokenize`).
- `feature/`: `Features.kt` (registry: display name, level, detector; `implementedLevels = {J1a}`, so every feature above J1a is on the not-yet list), `FeatureScanner.kt` (token scan plus a structural pass: brace kinds, class members, ternary colons), `JdkNames.kt` (loads the two resource files).
- `ast/Nodes.kt`; `parse/Parser.kt`, `ExprParser.kt`, `TokenStream.kt`, `Braces.kt` for the J1a and J2 grammar; `check/Messages.kt` with the S001 to S005 and "Not supported yet" templates.
- `JavaRuntime`: `tokenize`, `editorProfile`, `check` (UNSUPPORTED first, else one SYNTAX), `run` (returns `Rejected` with `running programs` when `check` is clean).
- Resources `jdk-classes.txt` (372 names) and `jdk-members.txt` (1894 names), generated from JDK 21 by `JdkNamesGenerator`; Gradle task `:interp-java:generateJdkNames` regenerates them.
- Test sources: `JdkNamesGenerator`, `CatalogParser` (+ `CatalogParserTest`: 172 cases), `LexerTest`, `ParserTest`, `FeatureScannerTest`, `AstDump`. The catalog directory and the spec path reach the tests as system properties.
- `:app`: `lang/Languages.kt`, `ArchitectureTest` (import rule, no `INTERNET`), `ui/lab/LabScreen.kt` + `LabViewModel.kt` (plain text field, Check), `ui/lesson/feedback/DiagnosticsList.kt`.
Tests: `gradlew check :app:assembleDebug`: 109 passed, build successful. Done-when cases pass: TC-E01 to TC-E05 (code and line) and TC-U01 to TC-U15 except TC-U13 (exact feature, listed first). Every J1a and J2 catalog program parses. Data-driven extra: every catalog program above J1a is rejected only for features of its own level or earlier, and the registry is compared with the tables of INTERPRETER_SPEC 8.3.
Deviations from the documents:
- Documents contradict: INTERPRETER_SPEC section 2 lists `viz/VizAutoSelect.kt` among the `:trace` files, MILESTONES creates it in M4. Not created in M1.
- Documents contradict: the fixed sentence under unsupported features is "This is not a mistake in your code." in INTERPRETER_SPEC 8.3 and MILESTONES, and "This is not a mistake in your code. JavaVisual cannot run this yet." in ARCHITECTURE 6.1. Used the ARCHITECTURE text (authority for the app).
- Section 8.3 is incomplete: three names were added. `return` (J5): J1a does not list `return`, so `return` inside `main` needs a name; inside another method it is covered by "methods other than main". `TreeSet` and `LinkedHashSet` (J9b): both arrive with J9b but have no name in the table.
- Order of UNSUPPORTED diagnostics (the spec does not say): never-supported features first, then not-yet ones, each in source order, at most 5.
- One exception to "UNSUPPORTED wins": when `{` and `}` do not pair up, features that depend on knowing what is a class member (methods other than main, fields, constructors, initializer blocks, nested classes) are not reported; the brace error is shown first. Otherwise a stray `}` made the code after it look like extra methods.
- Imports are skipped by the feature scan ("accepted and ignored"), so an unused `import java.util.Scanner;` is not reported; using `Scanner` is.
- No types exist before the checker (M2), so: `String methods` are detected by method name on any value (`list.contains(x)` is named `String.contains()`); `{Type}.{method}()` is detected for static access only (`Math.cbrt()`, and fields without brackets: `Math.PI`, `System.err`); a planned static member of a later level is named the same way (`Character.isDigit()`). TC-U13 waits for M2 as planned.
- `jdk-classes.txt` holds top-level classes only (no `Entry`, `State`), to avoid clashes with learner names. `Map.Entry` members are written `Map.Entry.getKey`.
- S002 points at the brace that indentation says is the wrong one (TC-E02: line 4, the `if`), not at the last line. S003 shows the found token in single quotes ("Java did not expect 'x' here."); end of input is "the end of the file".
- The parser accepts a little more than J1a and J2 so the M2 checker can name the problem: any class name, calls and member access on anything, `(Name) x` casts, `case 1, 2:`, the escapes `\b \r \f \s \0`. With no checker yet, `check` reports nothing for type errors (TC-E06 and later).
- `assemble` throws `UnsupportedOperationException` until `harness/Assembler.kt` (M2). Nothing calls it yet.
- `check/Messages.kt` was created now (syntax templates only) because section 11 puts the templates there; M2's `check/*` extends it.
- `:interp-java` tests use `kotlinx-serialization-json` (`testImplementation`) to decode the catalog's JSON strings. Main dependencies are unchanged.
- App: the registry is held in `JavaVisualApp.runtimes` until `AppContainer` (M7); `check` runs on `Dispatchers.Default` until `InterpreterDispatcher` (M2); the Lab text is kept in the screen (`rememberSaveable`), not in the `StateFlow`, because a text field fed from a flow drops characters. `MainActivity` calls `enableEdgeToEdge()` and the manifest sets `adjustResize` so the Check button stays above the keyboard.
- MILESTONES still says "emulator" in commands and acceptance headings; the device is the Pixel 6 (CLAUDE.md).
Trace model changes: none (the model was created in this milestone and is frozen from here)
Known issues:
- Acceptance (updated 2026-11-11): checks 1 to 4 (Lab) PASSED on the Pixel 6, reported by the user. They were pending at the end of the M1 session because no device was attached.
- A `break` inside a loop without braces that sits inside a `switch` is not named as a loop `break` (the loop itself is). Irrelevant once M3 takes the J2 names off the list.
- Lint warnings unchanged (portrait lock, `allowBackup`, no launcher icon).
Next: M2

## M2: J1a evaluator, checker, narration, first player (2026-11-11)
Result: done with notes
Built:
- `:interp-java` `check/`: `Types.kt`, `Scopes.kt` (scopes, "did you mean"), `Flow.kt` (definite assignment), `Checker.kt`, and `Messages.kt` extended to every J1a code: E001 to E005, E007 to E010, E013 to E018, E026, E028. The checker writes types, constants and resolved variables onto the tree.
- `eval/`: `RValue.kt` (runtime values and `Arith`, Java's arithmetic, also used for constant folding), `Signals.kt`, `Machine.kt` (frames, scopes and heap in persistent collections), `TraceBuilder.kt`, `ExprEval.kt`, `Evaluator.kt`.
- `narrate/Narrator.kt` (rows N01 to N20, N26, N27, N31), `lib/Format.kt`, `harness/Assembler.kt` (`BODY`, `FILE`).
- `JavaRuntime`: `check` now runs feature scan, parser, checker; `run` executes and returns the trace; `assemble` works.
- Tests: `DifferentialRunner`, `CatalogTest` (`IMPLEMENTED_LEVELS = {J1a}`, plus the 15 unsupported cases), `NarratorTest`, `MessagesTest`, `EvaluatorTest` (snapshot shape, sharing between steps, three extra programs compared with the JDK, `assemble`).
- `:app`: `run/InterpreterDispatcher.kt` (one thread, 8 MB stack); `ui/player/*` (`PlayerState`, `PlayerScaffold`, `CodePane`, `NarrationBar`, `Transport`, `VariablesPanel`, `OutputPane`); Lab has a **Run** button that opens the player, and an "Edit code" button (and system back) that returns to the editor. `PlayerTest` on the JVM.
Tests: `gradlew check :app:assembleDebug`: 182 passed (trace 22, interp-java 147, lesson 1, app 12), build successful. Every J1a catalog case passes: 22 run cases (recorded stdout, every check, and the JDK on this machine agrees), 15 compile-error cases, and all 15 unsupported cases. **TC-U13 passes**: the checker knows `s` is a String, finds `String.codePointAt` in `jdk-members.txt` and reports `String.codePointAt()`.
Deviations from the documents:
- Documents contradict: M2 asks `NarratorTest` for rows N13, N14 and N18, and M3 says those narration rows are built in M3 (loops do not run before M3). The three templates exist and are tested now as plain functions; the evaluator starts using them in M3.
- Section 5 has no row for these, so the text is new: `break` in a switch ("break leaves the switch."); first assignment to a variable declared without a value ("x gets its first value, 5."); an assignment inside an expression ("i = 5 stores 5 in i, then gives 5."); `-=`, `*=`, `/=`, `%=` ("subtracts", "multiplies by", "divides by", "keeps the remainder after dividing by"); other compound operators tell only the effect; N15 with a literal on the left says "The left side is false, ...".
- `print`/`println` of a calculation that is not text gets the calculation sentence first ("7 / 2 is 3. Print "3" and end the line."). N19 and N20 show only the plain form.
- Long values are shortened with `...` in narration (34 characters where a sentence shows two values, 60 for one, 70 for printed text). Source text is never cut: if the line would pass 110, the first sentence is dropped as section 5 says.
- Scopes (the spec does not say): `scopes[0]` is `PARAMETERS` (empty for `main`), the method body is a `BLOCK` scope inside it, every `{ }` and every switch body is a `BLOCK` scope. The variables panel draws a box only for a scope that holds a variable.
- Strings on the heap (reading of rule 4.5): a String gets its `TextObj` the first time a variable holds it; text that is only printed never reaches the heap. Nothing is removed from the heap, so a replaced String stays.
- An exception's message `TextObj` is allocated before the exception's `RecordObj`.
- Step positions (the spec says "the exact expression or statement"): Start = the name `main`; End = the closing brace; Declare = the declarator (`a = 7`); Assign and Print = the expression without `;`; Condition = the condition, on the line of `if`; Switch = the selector, on the line of `switch`; Throw and Unwind = the failing sub-expression.
- `Event.Switch.target` uses the label's source text: `case 2`, `case "halt"`, `case TWO`.
- Valid Java that only the checker can see is reported as UNSUPPORTED with names that are not in section 8.3: `?: with two different kinds of value`, `System.out used as a value`, `PrintStream.{method}()` (the `{Type}.{method}()` pattern), and `arrays` for any use of `args`.
- Message forms beyond the templates of 8.2: E014 for one operand ("! does not work on int.", needed by TC-E20) and "= does not work here: it needs a variable."; E028 "This number is too large for long."; E003 for a `case` value that is not constant and for a switch on a wrong type; E010 with the hint "Did you mean public static void main(String[] args)?" when `main` is missing or has another signature; S003 "Java did not expect a declaration here." for a declaration that is the whole branch of an `if` (the parser accepts it, the checker reports it).
- E016 cannot be reached through `check` yet: the feature scan reports a `break` outside a switch as "Not supported yet: break" until M3. `MessagesTest` asks the checker directly.
- E007 is reported only for the statement right after a `break`. Full reachability comes with J5 (TC-E14).
- `Limits`, `RunOptions` and `inputOverrides` of `RunRequest` are not read yet: limits are M3, `inputOverrides` is M10.
- `assemble` throws `UnsupportedOperationException` for `FUNCTIONS` and `TYPES` (M25, M39).
- Section 11 lists files that later levels need and M2 does not: `eval/Calls.kt`, `check/Overloads.kt`, `harness/InputOverrides.kt`, the other `lib/*` files. Not created. `SourceText` (span to text) sits in `TraceBuilder.kt`.
- `CatalogTest` runs the checks `steps`, `count`, `events`, `var`, `novar`, `static`, `out`, `depth`, `max-depth`, `outcome`, `diag`. It fails loudly on `loop`, `alias`, `bucketcount`, `chain`; no J1a case uses them.
- Player: `PlayerScaffold(state, viz, modifier, onReachedEnd)`. `notes` and `hideSource` are not there yet (`ResolvedNote` arrives with lessons, `hideSource` is M10). Two tabs only, Variables and Output; M4 adds the visualizer tabs. `PlayerState.stepIndex` can be set only through `seek`, `forward`, `back`, `first`, `last`.
- `CodePane` has no syntax colors and does not dim wrapper lines: `CodeColors` is M5 and no lesson exists yet. The current line uses `primaryContainer`, a changed value `tertiaryContainer`, until `CodeColors`.
- Transport buttons are text (`|<`, `<`, Play/Pause, `>`, `>|`): ARCHITECTURE section 2 has no icon library. Play speed is fixed at 1 step per second until the setting exists (M10).
- The crash banner ("The program crashed." and the exception with its message) is shown on the last step, where the narration says nobody caught it.
- `InterpreterDispatcher` is held by `JavaVisualApp` until `AppContainer` (M7). The Lab's `check` and `run` both go through it. `PlayerState` is kept in `LabViewModel`'s state.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-13): checks 1 to 5 (Lab) PASSED on the Pixel 6, reported by the user. They were pending at the end of the M2 session because the phone was locked.
- `Double.toString` on the phone (ART) can differ from JDK 21 for a few values whose shortest form is debatable; section 7 item 8 accepts this.
- Inside a longer expression, a name on a skipped right side of `&&` or `||` stays a name in the filled-in text (`(true || f) && false`).
- From M1, unchanged: a `break` inside a brace-less loop inside a `switch` is not named as a loop `break`; lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M3

## M3: J2 loops (2026-11-13)
Result: done with notes
Built:
- `feature/Features.kt`: `implementedLevels = {J1a, J2}`. The six J2 names (`while loop`, `do-while loop`, `for loop`, `break`, `continue`, `labels`) are off the not-yet list.
- `check/Checker.kt`: `while`, `do-while`, `for`, `break`, `continue`, labels. Definite assignment through loops as Java defines it (a body might never run; a `do-while` body runs once; `while (true)` and `for (;;)` end only at a `break`; the update of a `for` runs after the body and after every `continue`). E016 for `break` and `continue` in the wrong place. E007 also after `continue`. E013 for a `final` variable from outside a loop that gets its value inside it and would get a second one in the next round.
- `check/Messages.kt`: `continueOutside`, `noSuchLabel`. `check/Scopes.kt`: `visibleSymbols`.
- `eval/Evaluator.kt`: the three loops, `continue`, labeled `break` and `continue`, through switches and nested blocks. `eval/Machine.kt`: `Frame.loops` (`pushLoop`, `setLoop`, `popLoopsTo`). `eval/Signals.kt`: `ContinueSignal`, `LimitSignal`.
- `eval/TraceBuilder.kt` enforces `Limits` (steps, output, heap); `JavaRuntime.run` passes `RunRequest.limits`. `Outcome.LimitHit` is returned.
- Narration rows N13, N14 and N18 are now told by the evaluator (the templates are from M2).
- Tests: `CatalogTest` (`IMPLEMENTED_LEVELS = {J1a, J2}`, the `loop` check, `Limits(maxSteps = 1000)` for TC-C15), `EvaluatorTest` (loop positions, loop scopes, jumps, the three limits, two more programs compared with the JDK), `NarratorTest` (N13, N14, N18 on real runs), `MessagesTest` (E016, loops in E004, E005, E007, E013, E015), `FeatureScannerTest` and `ParserTest` changed for J2.
- `:app`: the player's banner also shows a limit: "Stopped after 20,000 steps. This loop does not end." `PlayerTest`: nested loop forward and backward, the inner counter's box, the limit.
Tests: `gradlew check :app:assembleDebug`: 199 passed (trace 22, interp-java 161, lesson 1, app 15), build successful. Every J2 catalog case passes: 22 run cases (recorded stdout, every check, and the JDK on this machine agrees for the 21 differential ones) and 4 compile-error cases. No catalog check had to be changed.
Deviations from the documents:
- Rule 4.8, reading: the run stops right after the step that reaches the limit, so the trace holds exactly `maxSteps` steps. The step that ends the run anyway (`End`, or the last `Unwind`) never counts as hitting it: a program that ends on its last allowed step is `Normal`.
- Rule 4.8 says `OUTPUT` and `HEAP` "work the same way" and no more. Built as: the print that reaches `maxOutputChars` is cut there, so `stdout` is never longer than the limit; the heap is counted when a step is recorded, so the last step can show a few objects more than `maxHeapObjects`. `maxCallDepth` is not read yet (J5).
- A `for` without a condition makes no `Condition` step (rule 4.2: one per check, and there is no check).
- Step positions: a loop's `Condition` step is on the line where the condition starts (TC-C04 needs this for `do-while`). Init and update steps are on their own lines, like ordinary statements.
- Scopes (the spec does not say): a `for` has one `LOOP` scope for its init variables, open for the whole loop, also when it declares nothing. `while` and `do-while` have none. A body in braces is a `BLOCK` scope that is new in every round.
- `LoopPos.run` is counted per line of the loop keyword, as section 3.2 says. A label's line is not used.
- Section 8.2 has no code for these, so the text is new: `break outer;` with no loop of that name around it is E016 "break outer only works inside a loop labeled outer." (same for `continue`); a label used twice, one inside the other, is E004 "outer is already declared on line 3."
- Valid Java outside J2, named by the checker with a name that is not in section 8.3: `labels on statements that are not loops` (a label on a block or an `if`, or two labels on one loop).
- Narration not in section 5: "continue outer skips to the next round of the outer loop."; a labeled break out of one loop says "break outer leaves the loop.", out of three "break outer leaves all 3 loops."
- Player: the steps banner shows the real number of steps of the trace ("20,000" with the default limit). Texts for the other two limits are new: "Stopped: the program printed too much." and "Stopped: the program made too many objects."
- TC-H07 (level J7) needs nothing beyond J1a and J2, so it already runs. `FeatureScannerTest` checks that it gives the recorded output instead of expecting it to be rejected.
- `CatalogTest` still fails loudly on `alias`, `bucketcount`, `chain`; no J1a or J2 case uses them.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-13): checks 1 to 4 (Lab) PASSED on the Pixel 6, reported by the user. They were pending at the end of the M3 session.
- One String has no length limit. A loop that doubles a String (`s += s;`) about 27 times can use up the phone's memory before any limit stops the run, and that would close the app.
- E007 is reported only right after `break` or `continue`. Code after a loop that can never end (`while (true)` without `break`) is not reported, and a body that can never run (`while (false)`) is accepted. Full reachability comes with J5.
- `while (true)` is narrated as "true is true. Run the loop body (round 1)." It follows the template; it reads oddly.
- Solved from M1 and M2: the note about a `break` in a brace-less loop inside a `switch`, and "E016 cannot be reached through `check`".
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M4

## M3 follow-up: text length limit, `while (true)` narration (2026-11-13)
Result: done
Asked for by the user after M3's acceptance; not a milestone of `MILESTONES.md`.
Built:
- A String cannot grow past `Limits.maxTextChars` (default 10,000). `eval/ExprEval.kt` `join`: `+` and `+=` on text cut a longer result at the limit; `eval/TraceBuilder.kt` then stops the run at the step that shows it, with `Outcome.LimitHit(LimitKind.TEXT)`. This is how `OUTPUT` already works (the print that reaches the limit is cut and is the last step). `s += s;` in a loop now stops at about the 14th round.
- Player banner for it: "Stopped: a text grew too long."
- A condition that is just `true` or `false` is told as "The condition is always true." / "The condition is always false." instead of "true is true.": `while (true)` reads "The condition is always true. Run the loop body (round 1)." The same holds for `do-while` and `if`, and through brackets. `narrate/Narrator.kt` `constantTest`, used by `ExprEval.explainTest`.
- Tests: `EvaluatorTest` (cut at the limit, `+` and `+=`, a text of exactly the limit, the default limit on a doubling loop), `NarratorTest` (the new sentence), `ModelTest` (the default).
Tests: `gradlew check :app:assembleDebug`: 202 passed (trace 22, interp-java 164, lesson 1, app 15), build successful.
Deviations from the documents:
- INTERPRETER_SPEC sections 2, 3.1 and 4.8 do not know this limit. The documents were not edited; they should take over `maxTextChars` and `TEXT` when they are next revised. (Updated 2026-11-13: done at the user's request. Sections 2, 3.1, 4.8 and the list of differences in section 7 now describe `maxTextChars` and `TEXT` as built.)
- The last step of such a run shows the text cut at the limit, a value real Java would not have. Real Java would go on until `OutOfMemoryError`.
- The user's example sentence was "The condition is always true, so the loop runs again." Built with the second sentence of N13 instead, because it keeps the round number and "again" is wrong for round 1.
- The narration sentence is not in section 5.
Trace model changes (additive):
- `Limits.maxTextChars: Int = 10_000` (new last field with a default).
- `LimitKind.TEXT` (new enum constant). The only `when` over `LimitKind` is the player's banner.
Known issues:
- Solved from M3: "One String has no length limit" and "`while (true)` reads oddly".
- `Event.Condition.evaluated` holds the values in full, so a long loop whose condition compares two texts near the limit keeps a long line for every check. No program of the course does this.
- Not checked on the Pixel 6 yet: a `s += s;` loop in the Lab shows the banner; `while (true)` shows the new sentence.
Next: M4

## M4: First visualizers (2026-11-13)
Result: done with notes
Built:
- `:trace` `viz/VizAutoSelect.kt`: `VizAutoSelect.select(trace)`, all twelve rules in one pass over the steps, cut to four. `VizAutoSelectTest` (14 tests on hand-made traces, one or more per rule).
- `:app` `ui/viz/VizHost.kt`: `VizHost(spec, trace, stepIndex, modifier)` with the placeholder "This view is not available yet"; `tabLabel` (the twelve tab names) and `hasView`. Also what the visualizers share: `PanCanvas` and `PanState` (a drawn grid the learner drags in both directions; only the cells in view are drawn), `GlyphCache`, `rememberStepPulse` (the 250 ms flash, only between neighbouring steps), `valueOf`, `writtenName`, `lastAtOrBefore`.
- `ui/viz/IterationTableViz.kt`: `buildIterationTable` and the table. One row per `(run, round)`, the current row highlighted, the cell the step wrote in the "changed" color, a divider between runs, rows removed when stepping back.
- `ui/viz/CounterGridViz.kt`: `buildCounterGrid`, `CounterGridIndex.stateAt`, two counter chips with the condition as written and filled in, the grid with cells numbered in visiting order, the caption `inner body runs so far: N`.
- `ui/viz/CharGridViz.kt`: `buildCharGrid`, `charGridAt`, `firstDifference`; `CharGridViz` (display mode: one character per cell, what the step printed highlighted, a cursor cell, the `·` switch for dots and line-end marks) and `CharGridCompare` (compare mode: expected above actual, the first cell that differs outlined in the error color in both).
- `ui/player/PlayerScaffold.kt`: tabs from `viz` (`playerTabs`, `initialTab`): Variables, one tab per spec, Output. The row scrolls when there are more than four tabs.
- Lab: `LabViewModel` picks the visualizers with `VizAutoSelect.select` on the interpreter thread (`LabUiState.viz`) and `LabScreen` passes them to the player.
- Tests in `:app`: `IterationTableVizTest`, `CounterGridVizTest`, `CharGridVizTest` (index builders on real runs, and `PanState`), `AutoSelectOnRealRunsTest` (what the Lab offers for real programs), `PlayerTest` (tabs), `ArchitectureTest` (files in `ui/viz` import only `:trace`, the theme and `R`).
Tests: `gradlew check :app:assembleDebug`: 245 passed (trace 36, interp-java 164, lesson 1, app 44), build successful.
Deviations from the documents:
- Which tab is open first. VISUALIZERS section 1 says "the first lesson-specified visualizer"; the Lab has no lesson. Built as one rule for both: the first spec in `viz` that has a built view, otherwise Variables. So a triangle opens on Grid, a single loop on Table, a crash on Variables (Unwind is still a placeholder).
- Tab order (the document does not say where Output sits when a `charGrid` is listed): specs keep the order given, and the plain console is added at the end only when no `charGrid` is listed.
- Placeholder tabs show in the Lab now, as section 16 says: **Unwind** for a program that throws (until M48) and **Digits** for `% 10` with `/ 10` (until M22).
- Counter grid, where section 5 is silent: the grid grows with the run (rows = outer rounds started, columns = the furthest inner round so far), so nothing of the future is shown. It shows one run of the outer loop; when the outer loop starts again the grid starts again. A column head is the inner counter's value at the latest start of that inner round, so with `j = i` the heads change from row to row. A cell is "current" only while the inner body runs. A loop without an init part has no counter: heads are round numbers and the chip says `loop on line N`, unless the spec names `outerVar` / `innerVar`.
- Iteration table, where section 4 is silent: a row is highlighted only while the current step is one of its steps (not during `i++` of a `for` or the last check). An assignment inside a loop condition is not a row step of its own; the check after it is.
- `VizAutoSelect`, readings of section 17: rule 4 adds nothing when no variable holds the table. Rule 7 takes a `RecordObj` as an exception when a `Throw` or `Catch` names it or its type ends in `Exception` / `Error` or is `Throwable`, and as an iterator when its type ends in `Iterator`. Rule 8 `pointers` = `int` variables of the executing frame whose value equals the index of an element that step read or wrote. Rule 9 counts every nested pair of the executing frame, and a tie goes to the pair met first. Rule 10 = some `Declare`/`Assign` source text contains `name % 10` and an `Assign` is `name /= 10` or `name = name / 10`. Rule 11 "most iterations" = rounds over all runs of the loop; "assigned" includes declared with a value; variables are listed in the order first assigned. Rules 4 and 7 look at a heap only when it has grown since the last look.
- Animation (rule 3): only the flash of the changed cell, the current grid cell and the counter chip. No `AnimatedContent`; nothing slides.
- Colors: "changed" is `tertiaryContainer`, as in the variables panel, until `CodeColors` (M5). The "read" color is not used yet: no step has `reads` before J6.
- `CharGridViz` takes `dotsDefault: Boolean = false` after `modifier`; the setting arrives in M10. Line-end marks show only with dots on. A tab character is one cell.
- The two grids are drawn on a canvas with their own drag scrolling instead of scroll containers, because a 20,000-character line or a 6,000-cell row is larger than a scroll container may be. No library was added.
- `PlayerScaffold` still has no `notes` and `hideSource` (lessons, M10). `hasView` and `tabLabel` are public functions of `VizHost.kt` that the documents do not name.
- Solved from M1: `viz/VizAutoSelect.kt` now exists, as INTERPRETER_SPEC section 2 lists it.
Trace model changes: none (`VizAutoSelect.kt` is a new file with no model type in it)
Known issues:
- Acceptance (updated 2026-11-13): checks 1 to 4 (Lab) PASSED on the Pixel 6, reported by the user. They were pending at the end of the M4 session. During that session the debug build was installed on the Pixel 6 and driven over adb, light theme only, with programs typed in by `adb shell input`: a triangle with `n = 4` showed the Grid tab filling 1 to 10 with both chips, the Output grid with the `·` switch, highlight and cursor; a `while` loop showed the Table growing and shrinking. Not seen by anyone yet: TC-C19's leading spaces as dots, the dark theme, and compare mode (nothing uses it before M9).
- Solved from the M3 follow-up: both were seen on the Pixel 6 in this session. `s += s;` in `while (true)` stops at step 30 with "Stopped: a text grew too long." and the app stays responsive; the check reads "The condition is always true. Run the loop body (round 1)."
- Text typed in over adb went through the phone's keyboard, which turned `i` into `I` and `args` into `ARGS`. Not checked whether typing by hand does the same in the Lab's temporary text field; M5 replaces that field. (Updated 2026-11-13: the user saw the same when typing by hand. Solved in M5.)
- Rule 8 as written will also name a variable that only happens to equal an index (a `count` that is 0 when `a[0]` is read). Nothing can reach it before J6; look at it again in M30.
- A grid larger than the area scrolls by dragging and has no scroll bar. On the Pixel 6 four grid rows fit without scrolling.
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M5

## M5: Code editor (2026-11-13)
Result: done with notes
Built:
- `ui/theme/CodeColors.kt`: one color per `TokenKind` and the marks (current line, current span, changed value, read value, error underline, unsupported banner), a light and a dark set, handed down by `JavaVisualTheme` as `LocalCodeColors`.
- `ui/editor/Indent.kt`: the indentation rules as plain functions. Enter keeps the line's indentation and adds one `indentUnit` after `blockOpen`; `blockClose` on a blank line first takes one `indentUnit` away; Tab is one `indentUnit`.
- `ui/editor/EditorState.kt`: text, cursor and undo history. Everything goes through it: the keyboard (`onValueChange`), the symbol keys (`insert`, `tab`, `moveCursor`), `moveTo`, `undo`, `redo`. Up to 100 snapshots, one per burst of edits; a pause of more than 500 ms ends a burst.
- `ui/editor/Highlight.kt`: the `VisualTransformation` that colors tokens, offsets unchanged.
- `ui/editor/SymbolRow.kt`: `Tab`, the profile's symbol keys, cursor left and right, Undo, Redo, in one row that scrolls sideways.
- `ui/editor/CodeEditor.kt`: the signature of ARCHITECTURE section 12. Line-number gutter, dimmed header and footer, the field without soft wrap inside a sideways scroll, a wavy underline per diagnostic, the `DiagnosticsList` under the code (a tap moves the cursor there), the symbol row at the bottom.
- Lab: the temporary text field is gone. `LabScreen` shows Check and Run on top and `CodeEditor` under them; a new snippet starts with the cursor inside `main`. `LabViewModel` gives the screen `editorProfile` and `tokenize`.
- `DiagnosticsList` takes an optional `onSelect`.
- The marks of the player and the visualizers (current line, current span, changed value and its flash, the unsupported box) now come from `CodeColors`. The values are the ones used before, so nothing looks different.
- Tests on the JVM: `IndentTest` (12), `EditorStateTest` (20), `HighlightTest` (8).
Tests: `gradlew check :app:assembleDebug`: 285 passed (trace 36, interp-java 164, lesson 1, app 84), build successful.
Deviations from the documents:
- Keyboard, asked for by the user: the field uses `KeyboardType.Password`, the fallback section 12 names, with `capitalization = None` and `autoCorrectEnabled = false`. The first choice of section 12 (`KeyboardType.Ascii`) is what the Lab's old field had, and on the Pixel 6 it turned `i` into `I` and `args` into `ARGS`, by hand and over adb. The text stays readable because the field has `Highlight`, not a password transformation. Section 12 should name `Password` as the rule, not as the fallback. (Updated 2026-11-14: done. Section 12 now names `KeyboardType.Password` as the rule.)
- Where things sit (section 12 gives no layout for the Lab): `DiagnosticsList` and `SymbolRow` are parts of `CodeEditor`, so the symbol row is the last thing above the keyboard. The Lab's Check and Run moved above the editor. The symbol row is always shown, also with the keyboard closed.
- Enter looks only at the text before the cursor, and blanks after `blockOpen` do not hide it (`{  ` still opens a block). `blockClose` counts a line as blank after the selection is removed; with fewer blanks than one unit it takes them all; a line indented with a tab loses the tab. A Tab character from a keyboard becomes `indentUnit`. The rules hold for the keyboard and for the symbol keys alike.
- A tap on a message puts the cursor at the diagnostic's line and column, not only on the line.
- The wavy underline is drawn by the editor (Compose has no wavy text decoration). A span without width, like a missing `;`, gets a mark one character wide.
- Undo, where section 12 is silent: a snapshot holds text and cursor; undo and redo end the burst; a new edit empties redo; moving the cursor is not an edit. The history is not kept when the app is restarted; text and cursor are (`EditorState.saver`).
- `EditorState(text, profile, cursor, now)`: it takes the `EditorProfile`, because the symbol keys must follow the indentation rules. The state is kept in the screen (`rememberSaveable`) and the screen passes the text to `LabViewModel.check` and `run`, as before; section 6.1 says the ViewModel reads the editor text.
- Not built, because they belong to later milestones: drafts (Lab snippets M7, lesson drafts M9), the editor font size setting (M10; fixed at 14 sp with a line height of 20 sp).
- `CodePane` still has no syntax colors and does not dim wrapper lines. VISUALIZERS section 1 asks for both, M5 does not list them, and the documented `PlayerScaffold` has no way to get tokens (no `tokenize`, no language). A document should say which milestone does this and how the tokens reach the player. (Updated 2026-11-14: decided. M7 builds it; tokens and the editable lines travel inside `PlayerState`, filled in by `playerState(...)`. See `VISUALIZERS.md` section 1 and the M7, M8 and M9 entries of `MILESTONES.md`.)
- `CodeColors` has more than section 11 lists: the text colors that go with a background (`onChangedValue`, `onReadValue`, `onUnsupportedBanner`) and `changedFlash`. Code without a token color is drawn in `identifier`. "Current row" in the table and "visited cell" in the grid still use `primaryContainer` of the color scheme.
- Header and footer are dimmed and not colored. The Lab passes none, so they were not seen on a device; first used in M9.
- `HighlightTest` is an extra test file. No library was added.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-14): checks 1 to 6 (Lab) PASSED on the Pixel 6, reported by the user. They were pending at the end of the M5 session. In that session the debug build was installed on the Pixel 6 and driven over adb, dark theme only. Seen: `i args i i. i the teh` typed with `adb shell input text` and `i`, `args` typed by taps on the phone's own keys stay exactly as typed; the keyboard shows no suggestions (reported input type `0x20081`); the symbol row sits directly above the keyboard and ends with the cursor keys, Undo, Redo; Enter after `{` indents and `}` moves left, from the keyboard and from the symbol row; Check on a missing `;` underlines the place and a tap on the message moves the cursor there; a long line scrolls sideways and the numbers stay; Undo and Redo step through edits; Run opens the player. Not seen by anyone yet: the light theme, selecting, copying and pasting by hand.
- The password keyboard of the Pixel 6 has a row of digits, and no glide typing or voice input. Other keyboard apps were not tried.
- After a line has been scrolled far to the right, Undo can leave the code a few characters to the right although the cursor is in view. Dragging brings it back. (Updated 2026-11-14: solved. The view stayed where the shorter text ends, because the cursor was in sight and nothing brought it back. After an edit, an undo or a redo `CodeEditor` now scrolls to the start of the lines whenever the cursor can be seen from there. Seen on the Pixel 6, light theme: a long line, Undo, and the code is back at the left edge; Redo scrolls to the cursor again.)
- The mark for a missing `;` is one character wide and easy to overlook; the message under the code names the line. (Updated 2026-11-14: solved. A span without width is now a filled box in the error color, as high as the line and two characters wide, with a thicker wavy line. Seen on the Pixel 6, light theme, after `int x = 5`. ARCHITECTURE section 12 describes both changes.)
- `tokenize` runs on every keystroke on the main thread, as section 13 says. Its time was not measured.
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M6

## M6: Lesson engine and the example lesson (2026-11-14)
Result: done with notes
Built:
- `:lesson` `model/Course.kt`, `Lesson.kt`, `Phase.kt`; `load/LessonJson.kt` (strict: unknown key, missing key or wrong value is a `LessonFormatException`).
- `engine/Programs.kt` (assemble, run, cache of 64 runs; limits: 200 steps for lesson programs, 2,000 for reference runs, the default 20,000 for learner code, buggy code and mutants), `StepFinder.kt`, `Derive.kt`, `Normalize.kt`, `Divergence.kt`, `Misconceptions.kt` (mutants, the 20 generic rules, `GenericFeedback`), `Feedback.kt`, `Grader.kt`.
- `validate/LessonValidator.kt`: every rule V01 to V40 except V13, which `LessonAssetsTest` runs against the real JDK on the programs the validator hands on.
- Assets: `feedback/generic_java.json` (20 rules), `lessons/java/course.json`, `java-s02-l15.json` (a test proves it equals LESSON_FORMAT section 13 character for character), `java-s02-l12.json` (Day 24, new, no `warmup`).
- `:app`: `data/repo/LessonRepository.kt`, `ui/learn/LearnScreen.kt` and `LearnViewModel.kt`: the Learn tab lists `Day 24 · A loop inside a loop` and `Day 27 · The inner limit can be the outer counter`, not tappable.
- Tests: one per engine file plus `LessonJsonTest`, `ProgramsTest`, `LessonValidatorTest` (each rule broken once on the real file), `LessonAssetsTest`, `Day24LessonTest`, and `LessonRepositoryTest` in `:app`. The M0 placeholder of `:lesson` is removed.
Tests: `gradlew check :app:assembleDebug`: 415 passed (trace 36, interp-java 164, lesson 127, app 88), build successful. The "Done when" list holds in `GraderTest`: each of the five mutants returns its `why`; the solution passes all five tests; removing `j++` yields `infinite-loop`; `Scanner` code gives a rejected report with an `UNSUPPORTED` diagnostic; a wrong `j` in row 3 reports "Row 3, column j is not right." and replays that row's step.
Deviations from the documents:
- `Grader.runTests` and `explain` have one more parameter than ARCHITECTURE 5.3 shows: `strictWhitespace: Boolean = false`. The documented signatures cannot carry a phase's `strictWhitespace`. (Updated 2026-11-14: done. ARCHITECTURE 5.3 shows the parameter on both.)
- The driver-line rules (`prints-instead-of-returns` and the four after it) and `input-variable-missing` are detected by `Misconceptions.rejected(diagnostics, assembled, test)` and tested, but `explain` cannot call it: its documented arguments do not include the learner's code, so it cannot tell which lines are driver lines. To be wired in M10 (`H001`) and M25 (functions mode); the signature of `explain` or `TestReport` must grow for it. (Updated 2026-11-14: decided. M10 wires it: `TestReport` gets `rejectedIn` and `rejectedTest`, and `explain` calls `Misconceptions.rejected`. M25 only proves the five driver-line rules on the first functions-mode lesson. See ARCHITECTURE 5.3 and the M10 and M25 entries of MILESTONES.)
- Output-shape rules: `integer-division` is tried before `output-stops-early`, not in the order of LESSON_FORMAT section 10. `3` for `3.5` is also a start of the expected output and would be told "stops too soon".
- `extra-line-breaks` and `missing-line-breaks` also compare the raw outputs, so `println(j + " ")` for `print(j + " ")` is recognised.
- CURRICULUM Day 24 names two mutants the format cannot express, because a mutant is one find/replace on one line: "rows and columns swapped" (two lines) and "`println` inside the inner loop" (a line moved). Day 24 has four one-line mutants instead: `outer-uses-cols`, `inner-uses-rows`, `inner-stops-early` (`j < cols`), `println-per-star` (`println("*")`). A learner who swaps both limits gets the generic `extra-line-breaks`. CURRICULUM or the mutant format should be changed. (Updated 2026-11-14: decided. The format changes: a mutant may change two lines, with an optional second edit `also` (LESSON_FORMAT 9.3, V34). A planted bug may already be two lines, and "a misplaced statement" cannot be one. M9 builds `also` and gives Day 24 `limits-swapped` and `println-in-inner-loop` beside the four it has; CURRICULUM Day 24 lists all six. Until M9 the loader rejects `also`.)
- Day 24: the fix program is a square with one input `n`, not a rows-by-cols rectangle, so the from-scratch rectangle is a program the learner has not seen (quality bar 7).
- Engine sentences are in Kotlin (`Feedback.kt`, `Headlines`): they describe a position or an event of one run ("Row 3, column j is not right.", "Line 1, position 3: expected the line to end, but your code printed "2".", "The program crashed on line 4.", "The program did not stop."). Every explanation of a misconception comes from JSON.
- `misconceptionId` of a foreseen wrong predict answer is `<item>.wrong<n>`, for example `p1.wrong1`. Feedback for predict has no `diff`, so the answer is never shown.
- The endless loop is the open loop with the most rounds at the last step (the innermost of equals). Any limit hit inside a loop is told as `infinite-loop`.
- `crash-index` with length 0 and `crash-null` without a name in the message fall back to `crash-other`.
- V13 skips programs run with `inputs` (the JDK cannot be given them) until M10. `fix.viz` is checked on the buggy code with the first test, `write.viz` on the solution with the example test.
- `DifferentialRunner` stays a test source of `:interp-java`; `lesson/build.gradle.kts` copies that one file into the lesson tests' sources with a `Sync` task. No library was added.
- `LessonJson.parseGenericFeedback`, `Programs.assemble(language, mode, code, test)` and `Programs.run(language, program, detail)` are additions. `LessonRepository` has an internal constructor taking a file reader, for JVM tests. `ui/learn/*` was started now with a plain list; M7 builds the real screen.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-14): checks 1 and 2 PASSED, reported by the user. They were pending at the end of the M6 session. Check 1 (Learn shows the two lessons on the Pixel 6) was not looked at on the phone in this session; `LessonRepositoryTest` proves the rows. Check 2 (the V30 failure at the terminal) was not run by hand either: my attempt to edit the file from the shell did not change it. `LessonValidatorTest.v30AWrongAnswerMustBeWrong` makes the same change in memory and gets exactly one `V30` problem on `p1`.
- M6 is not committed. (Updated 2026-11-14: committed as `5fcd1a3`.)
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M7

## M7: Storage, Learn screen, lesson shell, Watch (2026-11-14)
Result: done with notes
Built:
- `data/db/Entities.kt` (the seven tables of ARCHITECTURE section 8), `Daos.kt` (seven DAOs), `AppDatabase.kt` (`javavisual.db`, version 1; `app/schemas/.../1.json` now holds the full schema).
- `data/repo/ProgressRepository.kt` (every function of section 9, `LessonState`, and the lock rule as the plain function `lessonStates`), `LabRepository.kt`, `SettingsRepository.kt` (the five keys with their defaults).
- `di/AppContainer.kt`: registry, `Programs`, database, the four repositories, `InterpreterDispatcher`, `grader(language)`. `JavaVisualApp` holds only the container.
- `BuildConfig.UNLOCK_ALL`: `false` by default, set from `-PunlockAll=true` in the debug build type only.
- `ui/learn/*`: a "Continue" card, one card per stage that opens to its lessons, a drawn state icon per lesson (lock, open circle, half circle, check). A locked lesson is not clickable.
- `ui/nav`: `LessonRoute(lessonId)`, without the bottom bar.
- `ui/lesson/LessonScreen.kt`, `LessonViewModel.kt`, `PhaseStepper.kt`, `phase/WatchPhase.kt`: the stepper (Watch, Predict, Trace, Fix, Write), Watch with its segments one after the other, notes at their steps, then the takeaways. A segment is stored as watched when its last step is shown; when all are, `currentPhase` becomes `PREDICT`.
- Player: `PlayerState.tokens` and `editableLines`, the factory `playerState(trace, registry, assembled, initialStep)`, `CodePane(source, line, span, tokens, editableLines, modifier)` with token colors and dimmed wrapper lines, `ResolvedNote` and `PlayerScaffold(notes = ...)` with the note card; playing pauses on arriving at a note. The Lab and Watch make their players with the factory.
- Lab: the text is saved 500 ms after the last keystroke and when the app goes to the background; the snippet changed last opens at the start; `SnippetList.kt` (open, New, Delete with a question first), reached by a **Snippets** button beside Check and Run.
- Tests in `:app`: `ProgressRepositoryTest` (lock states, stored progress, snippets, settings), `LearnViewModelTest`, `LessonViewModelTest`, `LabViewModelTest`, `PlayerTest` (factory, colors, dimming, notes), with in-memory DAOs in `Fakes.kt`.
Tests: `gradlew check :app:assembleDebug`: 454 passed (trace 36, interp-java 164, lesson 127, app 127), build successful.
Deviations from the documents:
- The warm-up is M10, so until then every lesson starts at `WATCH`, also Day 27, which has a `warmup` (ARCHITECTURE 7.1 starts such a lesson at `WARMUP`).
- Predict, Trace, Fix and Write show one line, "Predict is not built yet. It comes with a later version of the app." After Watch, Predict is open in the stepper and shows that line.
- Takeaways do not appear by themselves. At the end of the last segment the **Next** button reads **Takeaways**; the last step stays on screen until the learner presses it. Watch is marked complete at once, as 7.3 says.
- Where the documents are silent on Watch: a segment opens when every segment before it has been watched; Back and Next move between segments; a lesson reopens on its first unwatched segment; the takeaways page has a "Go on to Predict" button. The stepper never moves the learner by itself.
- `PlayerScaffold(state, viz, modifier, notes, onReachedEnd)`: `notes` was added (VISUALIZERS section 1 lists it; Watch needs it). `hideSource` is still M10. Two notes on one step are shown in one card.
- A locked lesson is refused twice: Learn does not navigate, and `LessonViewModel` closes the screen and stores nothing.
- A lesson that has a row but whose previous lesson is not passed is `LOCKED` in a normal build (acceptance 5). The row is kept.
- `ProgressRepository`, `LabRepository` and `SettingsRepository` have an internal constructor that takes DAOs, beside the documented one that takes the database, so they run on the JVM without Room. `ProgressRepository.unlockAll` is readable; `recordAttempt` also counts the attempt in `item_progress`; `markPassed` sets `currentPhase` to `DONE`.
- ViewModels take their coroutine scope as a parameter (default: the main thread), because JVM tests have no main thread and no test library for coroutines is in ARCHITECTURE section 2. No library was added.
- Lab snippets, where the documents say only "saved and listed": a snippet is named `Snippet <id>`; the list shows the name and the first line that an empty program does not have; an empty program is not stored until something is written in it; deleting the open snippet leaves an empty program in the editor. There is no rename.
- `AppContainer` has no `Grader` field: the grader needs the generic feedback file, so it is `suspend fun grader(language)`. It also has `appScope`, in which snippet saves run so that one that has started finishes after the screen is gone.
- The Learn screen has no top bar yet: Settings is M10 and there is one course.
- No lesson state is shown as words; the icons have content descriptions ("Locked", "Not started", "In progress", "Passed").
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-14): checks 1 to 7 PASSED on the Pixel 6, reported by the user. They were pending at the end of the M7 session. Seen in that session on the Pixel 6, light theme, normal build: Day 24 open and Day 27 locked, a tap on Day 27 does nothing; the stepper with only Watch enabled; Watch with the editor's colors, lines 1, 2 and the two closing braces dimmed; a note card at its step; Next enabled only at a segment's end; the takeaways; after a restart Day 24 shows the half circle. Not seen by anyone: the dark theme, `-PunlockAll=true` on the phone, a snippet typed by hand and reopened, the Lab player's colors.
- The lesson's title, the stepper and the segment header take about a fifth of the screen, so the player is shorter than in the Lab: an 11-line program needs scrolling in the code pane, and the fourth grid row is cut until the grid is dragged.
- If an older build had already made `javavisual.db` with another schema, the app would stop at start. No build before M7 opened the database, so this cannot happen on the Pixel 6.
- `SettingsRepository` is not read by any screen yet (M10): theme, play speed and the other settings still have their fixed values.
- M7 is not committed. (Updated 2026-11-14: committed as `b40e664`.)
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M8

## M7 follow-up: the Grid tab reads as a map of runs (2026-11-14)
Result: done
Asked for by the user after M7's acceptance; not a milestone of `MILESTONES.md`. The user, as a learner, compared the numbers in the grid's cells with the Output tab and thought the program had printed "1" instead of "11".
Built:
- `ui/viz/CounterGridViz.kt`: a visited cell shows `#1`, `#2` and so on (`runLabel`). Row and column headers name the counter: `i = 1`, `j = 1` (built in `CounterGridIndex.label`). A new line above the grid: "Each box is one run of the inner body (row = i, column = j)", with the program's own counter names.
- Strings `viz_grid_map`, `viz_grid_outer_round`, `viz_grid_inner_round`.
- `CounterGridVizTest` expects the new headers and the `#` mark.
Tests: `gradlew check :app:assembleDebug`: 454 passed (trace 36, interp-java 164, lesson 127, app 127), build successful.
Deviations from the documents:
- VISUALIZERS section 5 says the grid is "headed by the counter values", cells are "numbered in visiting order", and names one caption. The document was not edited; it should take over the `#`, the `name = value` headers and the second caption when it is next revised. (Updated 2026-11-15: done at the user's request. Section 5 now describes the `#1` cells, the `i = 1` headers, both captions and the loop without a counter, as built.)
- Headers are drawn at 12 sp (they were 14 sp) so that `i = 1` fits a 40 dp box and the grid keeps its size. A box grows wider only when a header or a number does not fit: a long counter name, a value of two or more digits with a longer name, or more than 999 runs. The header column grows the same way.
- A loop without a counter (no init part, none named in the spec) keeps the round number as its header, and the caption says "row = outer round" / "column = inner round".
- The new caption is one more line above the grid, so the grid area is about 20 dp shorter.
Trace model changes: none
Known issues:
- Not seen on the Pixel 6 in this session.
Next: M8

## M8: Predict and Trace (2026-11-14)
Result: done with notes
Built:
- `ui/lesson/phase/PredictPhase.kt`: one question per page with its program (colored, wrapper dimmed, no line marked). Three inputs: a choice (options two side by side), one typed line, and the character grid. Back and Next between questions, then a closing page with "Go on to Trace".
- `ui/viz/CharGridViz.kt`: `CharGridInput`, the input mode of the character grid. Typing goes in at the outlined cell, Enter starts a new row, a tap moves the cell, the dots switch is the same as in the other modes. `PanCanvas` got an optional `onTap`.
- `ui/lesson/phase/TracePhase.kt`: the dry-run table. Given cells are filled and grey, the others are typed into. A closing page with "Go on to Fix".
- `ui/lesson/feedback/FeedbackSheet.kt`: a bottom sheet with the headline, the `why` when there is one, **Show replay** and **Try again**.
- `ui/lesson/feedback/ReplayOverlay.kt`: the replay covers the whole lesson screen, with the `why` (or the headline) on top and **Close**. Its `PlayerState` is built with `playerState(...)` and the item's assembled program, so it has colors and a dimmed wrapper.
- `LessonViewModel`: `submitPredict`, `submitTrace`, `openReplay`, `closeReplay`, `dismissFeedback`; pages for questions and tables with the same Back and Next as Watch. Every answer is stored as an attempt (answer, right or wrong, `misconceptionId`, replay step); a right answer marks the item done and brings the next item not done. When the last item is done the stored phase moves on (`PREDICT` to `TRACE`, `TRACE` to `FIX`).
- `:lesson` `engine/Derive.kt`: `predictOptions(lessonId, item, trace)`, the options of a choice in their fixed order.
- `ProgressRepository.items(lessonId)`: the item progress of a lesson, as a flow.
- Tests: `LessonViewModelTest` (11 new, one or more per acceptance check, on the real Day 27), `DeriveTest` (options), `CharGridVizTest` (where a tap puts the cursor).
Tests: `gradlew check :app:assembleDebug`: 465 passed (trace 36, interp-java 164, lesson 128, app 137), build successful.
Deviations from the documents:
- LESSON_FORMAT section 6 says the options are "in an order fixed by the item id". Built as fixed by the lesson id and the item id together. With the item id alone, every `p1` with four options would have its right answer in the same place in every lesson.
- The options of an output question are shown without the blanks at their end; otherwise the right answer would be the only one ending in a line break.
- Where the documents are silent: questions and tables open in order (one opens when every one before it is done); the stepper never moves the learner, so after the last right answer the learner is on a closing page with a button to the next phase; the page after a right answer says "Correct." and nothing more; a phase opens on its first item not done; an item that is done can be answered again and stays done.
- Predict and Trace also count as complete in the stepper when all their items are done, whatever phase is stored. Without this a verification build would never show them complete, because there the stored phase does not move unless the phases are done in order.
- `LessonViewModel` takes two more parameters: `grader: suspend (LanguageId) -> Grader` and a clock for the time of an attempt.
- The answers stay in the screen (`rememberSaveable`), not in the ViewModel, for the reason given in M1 (a text field fed from a flow drops characters). The ViewModel gets them on **Check**. A trace attempt is stored as rows of comma-separated cells.
- What is typed over a given cell cannot happen on screen; `submitTrace` uses the given value there in any case.
- The wrong cell is not marked in the table; the headline names it. `Feedback` carries no cell position.
- On the grid question **Check** sits beside the dots switch and the code gets 40% of the height, because with the keyboard open there is room for little else.
- `Replay.hideSource` is not read yet (M10; no predict or trace replay sets it).
- The header font of the two-counter grid is now 11 sp (the follow-up above says 12 sp): at 12 sp `j = 1` and `j = 2` touched on the Pixel 6.
- No library was added.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-15): checks 1 to 5 PASSED on the Pixel 6, reported by the user. They were pending at the end of the M8 session. Seen in that session on the Pixel 6, dark theme, `-PunlockAll=true`, driven over adb: Day 27 Watch with the new grid (`#1` to `#9`, `i = 1`, `j = 1`, the caption); Predict 1 with four options; `1 / 12 / 123` gives the sheet with "That would be print(j)..." and the replay opens on step 17 of 37, the print of the second `2`; Predict 3 with the grid, typed into with Enter between rows, and the triangle without the empty first line gives the explanation about row 1; the Trace table with row 1 filled. Not seen by anyone: the light theme, a right answer on the phone, the dots switch in input mode, a tap that moves the cursor, a wrong cell in the table, the closing pages.
- The phone now has the verification build, and Day 27 has a row with `w1` watched and two wrong attempts (`p1`, `p3`) from this session.
- With the keyboard open the screen is short: the grid question shows about five lines of code and four grid rows, the table about two rows at a time. Everything scrolls.
- The table does not scroll by itself to the cell being typed in beyond what the system does for a focused field.
- A choice whose options are long single lines wraps inside its half-width box.
- M8 is not committed. (Updated 2026-11-15: committed as `5a46459`.)
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M9

## M9: Fix and Write (2026-11-15)
Result: done with notes
Built:
- `:lesson` two-line mutants: `Mutant.also` (`MutantEdit`: `line`, `find`, `replace`) in `model/Lesson.kt`; `Misconceptions.mutate` makes both edits on the unchanged solution; `Misconceptions.occursOnce`; rule V34 as now written (the second edit fits too, and is on another line). Day 24 has its six mutants: `limits-swapped` and `println-in-inner-loop` are new. The example lesson is unchanged.
- `:lesson` `engine/Derive.kt`: `testName(test)`, how a test is named in the list (`n = 3`, `rows = 3, cols = 4`, or its `show`).
- `ui/lesson/phase/FixPhase.kt`: the story, **Run**, **Reset**, and the editor with the wrapper and the first test's input lines dimmed around the buggy code. It also holds what Fix and Write share (`CodeWorkspace`, `CodeActions`, the result page).
- `ui/lesson/phase/WritePhase.kt` (`body` mode): the prompt, the example test with what must be printed for it, **Run**, and an empty editor inside the dimmed program.
- `ui/lesson/phase/DonePhase.kt`: "Lesson passed" and a button to the next lesson ("Back to the lessons" after the last one).
- `ui/lesson/feedback/TestResultsList.kt`: one line per test with a mark. An edge test shows only its label until it fails; then its input is shown too.
- The result page of a run: how many tests passed, the list, the headline and the `why` for the first failed test, `CharGridCompare` (expected above actual, first difference outlined), **Show replay** and **Back to the code**. For a passed Fix: the `bugWhy` and "Go on to Write".
- `LessonViewModel`: `runCode`, `onCodeEdited`, `saveDrafts`, `resetCode`, `closeResult`, `tokenize`; `openReplay` also opens the learner's own run, built with `playerState(...)` and `programs.assemble(language, mode, code, test)` for the failed test. Drafts are saved 500 ms after the last keystroke, when Run is pressed, when the phase or the lesson is left, and when the app goes to the background. A failed run of Write is counted (`addFailedWriteRun`). Write passing every test calls `markPassed`, which unlocks the next lesson.
- `DiagnosticsList` in lessons: a rejected program shows its messages under the editor, with the "Not supported yet" box and "This is not a mistake in your code."
- `CharGridCompare` takes `line` and `column`: the place the tests name is outlined, in both grids.
- Navigation: `LessonScreen(onOpenLesson)`; the next lesson takes the place of the passed one on the back stack.
- Tests: `MisconceptionsTest`, `LessonJsonTest`, `LessonValidatorTest` (two-line mutants), `GraderTest` (a case for each new mutant, on code written the way a learner would), `DeriveTest` (`testName`), `Day24LessonTest` (the six mutants), `LessonViewModelTest` (17 new: one or more per acceptance check, and the gating), `CharGridVizTest` (`compareMarks`).
Tests: `gradlew check :app:assembleDebug`: 495 passed (trace 36, interp-java 164, lesson 140, app 155), build successful. The real JDK agrees with every run of the two new mutants (`LessonAssetsTest`).
Deviations from the documents:
- One button, **Run**, and it runs every test. The acceptance text reads "**Run** shows expected and actual..." and then "run tests"; ARCHITECTURE 6.5 knows only test runs ("a run counts as a failed run when it executed and at least one test failed"). So there is no separate run that is not graded. Run is disabled while the editor is empty.
- The result is a page that takes the editor's place, not the `FeedbackSheet`: the list of tests and the two grids need the room. The replay opens from its **Show replay** button, on the step `Grader.explain` names, also for the first run of the buggy code (the learner can step back to the start).
- `fix.viz` is used for the replay only when the code is still the code the lesson gave and the failed test is the first one, because that is what rule V21 checked it on. Every other run of learner code gets `VizAutoSelect`, as 6.5 says.
- **Reset** in Fix is not in the documents. Without it a learner who damages the buggy code has no way back, because the draft is kept and the undo history is not. It asks first ("Your changes will be lost."). Write has none.
- `DonePhase` is not a step of the stepper. Passing Write shows it. A passed lesson opens on it; every phase can be reopened from the stepper, but the Done page then comes back only by opening the lesson again.
- "Its input is revealed the first time it fails" (LESSON_FORMAT 9.2) is kept for the visit only: the schema of section 8 has no place for it. When the lesson is opened again, an edge test hides its input until it fails again.
- An attempt is stored only for a run that executed (`itemId` `fix` or `write`, `answer` = the code). A rejected program stores nothing and counts for nothing.
- In a verification build: Fix shows as complete once its tests pass in this visit, and the stored phase does not move (as for Predict and Trace in M8). Write passing every test passes the lesson there too, whatever phase is stored: ARCHITECTURE 7.2 names no other condition.
- The compare grids are shown for a wrong output only. A crash and an endless loop have no `Feedback.diff`; they show the headline, the `why` and the replay.
- The compare grids outline the place `OutputDiff` names. The grids used to look for the first character that differs, which is another place when the expected output has blanks at the ends of its lines (Day 27 prints `1 ` and the tests do not count the blank).
- While the keyboard is open the task is cut to its first line, so the editor has room. It uses `WindowInsets.isImeVisible`, which is marked experimental in Compose. No library was added.
- The editor shows the input lines of the first test in Fix and of the example test in Write. Diagnostics carry the line numbers of the first test of the list. The two agree as long as every test has as many `given` lines, which "the same variable names in every test" implies.
- `println-in-inner-loop` prints the same as `println("*")` with no `println()` after the loop, so its `why` is worded to fit both: "The line ends after every star. End the line once, after the inner loop has finished." The `why` of `limits-swapped` is the one of LESSON_FORMAT 9.3.
- `Day24LessonTest.swappingBothLimitsIsNotAMutantAndGetsAGenericRule` is gone: swapping both limits is a mutant now.
- Additions the documents do not name: `MutantEdit`, `Misconceptions.occursOnce`, `testName`, `CodeActions`, `LessonViewModel`'s parameter `saveScope` (the app scope, so a save finishes after the screen is gone), `LessonScreen`'s parameter `onOpenLesson`. The string `lesson_phase_not_built` is removed.
- Documents: LESSON_FORMAT 9.3 still ends with "Until then the loader rejects it as an unknown key"; `also` is read now. MILESTONES still says "emulator". (Updated 2026-11-15: the sentence is removed from LESSON_FORMAT 9.3 at the user's request, committed as `e7af0dc`.)
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-15): checks 1 to 9 PASSED on the Pixel 6, reported by the user. They were pending at the end of the M9 session. Seen in that session on the Pixel 6, dark theme, `-PunlockAll=true`, driven over adb, Day 27: Fix with the story, Run, Reset and lines 1 to 3, 10 and 11 dimmed; Run gives "Tests passed: 1 of 3", `n = 4` and `n = 3` failed, "one row" passed, the headline, and the triangle above the upside-down one with the second cell of row 1 outlined in both; Show replay opens the player on step 10 of 55 with the lesson's Grid; Write with the prompt, "Example: n = 3", the expected triangle, and an empty line 4 between the dimmed lines; the solution with `j <= n` typed over adb gives "Tests passed: 2 of 5", "two-digit numbers: n = 10", and "Every row shows all n numbers...". Not seen by anyone: the light theme, the fix passing with its explanation, the Done page and the next-lesson button, the Scanner box, an endless loop, a draft after a restart, Reset, a normal build passing Day 24.
- The phone has the verification build. Day 27 has from this session: one failed Fix run, one failed Write run (`failedWriteRuns` = 1), and a Write draft with the `j <= n` program on one line.
- On the Write page the box with the expected output was cut at the bottom on the phone (the task was limited to 200 dp). The limit is 260 dp now; the changed build is installed but was not looked at.
- A long line in the editor scrolls the fixed lines above and below out of sight too (the editor has scrolled sideways as one piece since M5).
- A failed run of Write is counted also in a lesson that is already passed.
- The result page does not say in words which test the two grids belong to; it is the first one with a cross.
- M9 is not committed. (Updated 2026-11-15: committed as `07aa6f7`.)
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M10

## M10: Hints, warm-up, file mode, settings (2026-11-15)
Result: done with notes
Built:
- `:interp-java` `harness/InputOverrides.kt`: `RunRequest.inputOverrides` is applied by `JavaRuntime.run`. `check/Messages.kt`: `H001`, "The tests need a variable named n declared in main." `InputOverridesTest` (11 tests: value replaced, several inputs, a whole expression, only the first declaration directly in `main`, and `H001` for a missing variable, one without a value, one declared only inside a block).
- `:lesson` `engine/Hints.kt` with `HintsTest`: the thresholds 3, 5, 7, how many runs are still needed, the open texts, the test hint 3 runs on, and the correct run itself (`Replay` with `hideSource = true`).
- `:lesson` rejected programs: `TestReport.rejectedIn` and `rejectedTest`, filled by `runTests`; `Grader.explain` calls `Misconceptions.rejected` and gives the rule's text as `why` (ARCHITECTURE 5.3). `GraderTest`: a file-mode Write passes with each test's inputs, `input-variable-missing`, and a rejection with no rule behind it.
- `PlayerScaffold(hideSource = ...)`: one card, "Source hidden", in place of the code and the narration.
- `feedback/HintSheet.kt` and the **Hint** button of Write. Locked it reads "Hint: 3 more failed runs" and counts down; then it opens the sheet with hint 1, later hint 2, later **Watch a correct run**, and a line saying when the next one opens.
- Hint 3: `LessonViewModel.openHintRun` plays the solution on the failing test in `ReplayOverlay` with the source hidden, under the title "A correct run for n = 10".
- `phase/WarmupPhase.kt` and the warm-up in `LessonViewModel`: a lesson with a `warmup` starts at `WARMUP`. The question is the earlier lesson's predict item. Right: straight to Watch. Wrong: the feedback sheet (its button reads **Go on**, not Try again) and the replay; when they are closed, the earlier lesson's watch segment named by the item's `review` plays, and at its end **Go on to Watch** opens. The result is stored in `warmup_result`.
- File mode: Fix and Write work with `mode: file` (an empty editor without fixed lines, tests named by their inputs, replays that show the value the test gave). A program the tests cannot use (`H001`) shows its message under the editor and the rule's text in a band above it; it counts for nothing.
- `DonePhase`: the code that passed and the lesson's solution, each inside the program of the example test.
- `ui/settings/*`: `SettingsScreen`, `SettingsViewModel`, `LocalAppSettings`. Theme (system, light, dark), editor font size (12 to 20), dots by default, play speed (0.5, 1, 2). Opened by **Settings** in a new top bar of Learn (`SettingsRoute`). `MainActivity` reads the settings, themes the app and hands them down; the editor reads its font size, the player its speed, every character grid its dots.
- Tests in `:app`: `LessonViewModelTest` (15 new: hints and their thresholds, hint 3, the solution in no state before passing, the Done page, the warm-up right, wrong, and reopened), `LessonFileModeTest` (4), `SettingsViewModelTest` (4).
Tests: `gradlew check :app:assembleDebug`: 538 passed (trace 36, interp-java 175, lesson 149, app 178), build successful.
Deviations from the documents:
- INTERPRETER_SPEC 10.1 says the initializer is replaced "at the AST level". Built as: the parsed program says where the initializer is, the test's text is put there in the source, and the result is read again from the start. The result is the same program. The gain: `Trace.source` holds the value the test gave, so a replay shows `int n = 10;`, and rule V13 can now give file-mode programs to the real JDK (the validator no longer skips them).
- Order of rejections with inputs (10.1 does not say): an unsupported feature or a syntax error in the learner's text is reported first; a file without `main` gets `E010`, not `H001`; `H001` points at the name `main`. `check` does not know inputs.
- ARCHITECTURE 6.6 says hint 3 runs on "the first currently failing test". Built as: the first failed test of the last failed run since the lesson was opened; with no such run (the lesson was reopened), the example test.
- The Hint button is disabled until hint 1 is open; it only shows the count. Hints stay available in a passed lesson.
- `hideSource`: the card is one line high and the views get the room of the code. VISUALIZERS section 1 does not give a size.
- Warm-up, where 6.7 is silent: no phase of the stepper is open before it is complete; **Go on to Watch** opens only when the review segment has been stepped to its end; a lesson left after a wrong answer reopens on the review, and the question is never asked twice; a right answer shows nothing and goes to Watch; the answer is also stored as an attempt with phase `WARMUP`; the choices keep the order they have in the earlier lesson. A verification build can leave the warm-up through the stepper, and then the stored phase stays `WARMUP`.
- A lesson that was started before M10 has a stored phase after `WARMUP`, so its warm-up is not asked.
- "Next to your code" (6.6) is built as one above the other: the phone is too narrow for two programs side by side. "Your code" is the newest correct attempt of Write, not the draft, so editing after passing does not change it.
- The text of a rejected program's rule is shown in a band above the editor; the diagnostic's message is in the list under it as before. `explain` uses the message of the diagnostic the rule was found for.
- Settings, where the documents are silent: the font sizes offered are 12, 14, 16, 18, 20 and the line height grows in proportion; play speed is on the screen (ARCHITECTURE 5.4 lists it, acceptance 4 does not); Settings has no bottom bar; Learn has a top bar with the app's name; nothing is drawn until the settings are read, so the app never flashes the wrong theme; the system bar icons follow the chosen theme.
- No file-mode lesson exists before M13. `LessonFileModeTest` reads Day 27 with its Write phase changed to file mode in memory; no asset was added.
- Additions the documents do not name: `AppSettings`, `SettingsRepository.all` and `EDITOR_FONT_SIZES`, `ProgressRepository.warmup` and `lastCorrectAnswer`, `Misconceptions.rejectedBy`, `VizHost`'s parameter `dotsDefault`, `PredictQuestion` (the question of Predict, shared with the warm-up), `CodeActions.onWatchHint`, `LessonViewModel.firstPhase` (in place of `FIRST_PHASE`), `FeedbackUi.retry`, `ReplayUi.hideSource` and `correctRunOf`. `PlayerScaffold`'s parameters are in the order `state, viz, modifier, notes, hideSource, onReachedEnd`, not the order of VISUALIZERS section 1.
- No library was added. MILESTONES still says "emulator". (Updated 2026-11-22: solved. At the user's request MILESTONES, ARCHITECTURE and CLAUDE.md now name the Pixel 6 over USB instead of the emulator and the `Medium_Phone` AVD; committed as `2c56e7c`. The `emulator.exe` line is gone from the MILESTONES commands and an `adb devices` line is in its place.)
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-22): checks 1 to 4 PASSED on the Pixel 6, reported by the user. They were pending at the end of the M10 session because no phone was attached. The user named two things in particular: the chosen theme survives an app restart, and the editor font sizes 12 to 18 work. Size 20 (the largest the Settings screen offers) was not named in the report.
- The phone still has Day 27 started in M8 and M9, so its warm-up will not be asked there. For acceptance 3 the app's data must be cleared first (or the app uninstalled).
- The dots setting is read when a grid is first shown; a grid that is already open keeps its switch.
- The font size setting changes the editor only. The code pane of the player and the code above a question stay at 14 sp.
- On the Done page each program gets half of the room that is left; a long program scrolls.
- A session cut by a power failure was resumed from the working tree; the gate was run on the finished tree.
- From M9, unchanged: a long line in the editor scrolls the fixed lines out of sight too; a failed run of Write is counted also in a passed lesson; the result page does not say in words which test the two grids belong to.
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M11

## M11: J1b interpreter level (2026-11-22)
Result: done with notes
Built:
- `feature/Features.kt`: `implementedLevels = {J1a, J2, J1b}`. `byte`, `short`, `float`, `wrapper types (Integer, Double, ...)`, `Math methods` and the `String.length()`, `charAt()`, `equals()`, `isEmpty()`, `valueOf()` names are off the not-yet list.
- `check/Types.kt`: `JType` has `BYTE`, `SHORT`, `FLOAT`, the five wrappers (`INTEGER`, `LONG_BOX`, `DOUBLE_BOX`, `CHARACTER`, `BOOLEAN_BOX`) and `OBJECT` (the parameter of `equals`; never a type of a variable). Promotion, widening and the constant rule (an `int` constant fits a `byte`, `short` or `char` when in range) follow Java.
- `check/Checker.kt`: boxing, unboxing and widening on assignment, casts, `?:`, compound assignment, `++`/`--`, conditions, `switch` selectors (`byte`, `short`, `Integer`, `Character`), operators on wrappers (`==` on two wrappers is identity; wrapper against primitive is by value), float literals, `Integer.MAX_VALUE` and the other limits as constants, and library calls (`libCall`).
- `check/Overloads.kt`: overload resolution in Java's two phases (identity and widening; then boxing and unboxing), most specific wins. Used for the library now, and for user methods in M24.
- `lib/Library.kt`, `MathLib.kt`, `WrapperLib.kt`, `StringLib.kt`: one `LibMethod` per overload. `Math`: `abs`, `max`, `min` (int, long, float, double), `pow`, `sqrt`, `round(float)` and `round(double)`, `floor`, `ceil`. Wrappers: `parseInt`, `parseLong`, `parseDouble`, `valueOf`, `toString`, `equals`, `intValue`, `doubleValue`, `MAX_VALUE` / `MIN_VALUE` (also `Byte`, `Short`). `String`: `length`, `charAt`, `equals`, `isEmpty`, `String.valueOf` (Object, boolean, char, int, long, float, double).
- `eval/RValue.kt`: `FloatV`, `ByteV`, `ShortV` and `BoxV` (a wrapper object with identity). `Arith` handles every operator for all of them, unboxes first, and throws `NullUnbox` for a null wrapper.
- `eval/Machine.kt`: `box` (the -128..127 cache for Integer, Long and Character below 128, and both Booleans; everything else is a new object), `convert` (boxing, unboxing, widening). A wrapper reaches the heap as a `BoxObj` the first time a snapshot shows it.
- `eval/ExprEval.kt`: library calls (receiver first, then arguments, left to right), `NullPointerException` for a null wrapper that is unboxed and for a call on a null receiver, `NumberFormatException` and `StringIndexOutOfBoundsException` from the library, each as an ordinary `Throw` step on the call.
- Narration: a library call is a calculation like an operator: `Math.max(a, b) is 7. New variable m holds 7.`
- Tests: `J1bTest` (18: seven programs and a list of exceptions run against the real JDK, the heap shape, narration, compile errors, unsupported members). `CatalogTest` now includes J1b: TC-A09, A15, A16, A21 pass, with the recorded stdout and the JDK agreeing. `FeatureScannerTest` and `MessagesTest` changed for the new level.
Tests: `gradlew check :app:assembleDebug`: 556 passed (trace 36, interp-java 193, lesson 149, app 178), build successful.
Deviations from the documents:
- INTERPRETER_SPEC section 6 lists the J1b wrapper methods as `equals`, `MAX_VALUE`, `MIN_VALUE`, `parseInt`, `parseLong`, `parseDouble`, `valueOf`, `toString`, `intValue`, `doubleValue`. Built as listed, with these readings: `toString` exists static and on a value (`Integer.toString(7)`, `n.toString()`), for all five wrappers; `valueOf` takes the primitive for all five and a String for Integer, Long, Double and Boolean; `intValue` and `doubleValue` exist on Integer, Long and Double only. Anything else of these classes is `UNSUPPORTED` with its real name (`Integer.longValue()`, `Integer.bitCount()`).
- `Byte`, `Short` and `Float` have no wrapper type: section 6 gives `Byte.MIN_VALUE/MAX_VALUE` and `Short.MIN_VALUE/MAX_VALUE` only. `Byte b = 1;` and `Float.parseFloat(...)` are reported as `class Byte` / `class Float`, not as the learner's mistake.
- Section 6 lists no `switch` rule for the new types. Built as Java has it: a `byte`, `short`, `Integer` or `Character` selector works (a wrapper is unboxed; `null` throws the usual NullPointerException of N16). A case label must fit the selector's type.
- Section 5 has no narration for library calls. Built as a calculation: `Math.max(a, b) is 7.` (the call is shown with its result, not with each argument filled in). A failing call says `Integer.parseInt("abc") is not allowed. Java throws NumberFormatException.`; a null wrapper says `count is null, so it has no int value. Java throws NullPointerException.`
- Exception messages: `NumberFormatException` and `StringIndexOutOfBoundsException` have the JDK 21 text (the tests compare it with the JDK, not the phone's runtime). A null wrapper unboxed: `Cannot call intValue() because count is null.` (our own text, as section 7 allows for NullPointerException). `Double.parseDouble(null)` throws a NullPointerException like Java; its message is our own: `Cannot parse null text.`
- A call statement that only reads (`Math.max(1, 2);`) emits no step, as rule 4.6 says.
- A `Throw` step from a library call has the call as its span and its line. The exception object comes after the String objects the call made, so its `HeapId` is not 1 when a text was already on the heap.
- `==` between two different wrapper classes is `E014` ("== does not work on Integer and Long.", Java says incomparable types). `String == Integer` is not reported (Java rejects it; nothing in the course writes it).
- `Overloads.kt` (listed in section 11 for J5) was created now, because library overloads need it. J5 reuses it.
- TC-H06 (level J7) now runs on J1b alone, so `laterLevelProgramsAreRejectedOnlyForFeaturesOfTheirLevelOrEarlier` lists TC-H06 and TC-H07 as already running; both give the recorded output. The test's size floor went from 90 to 80 cases because four cases left the "later" group. (Updated 2026-11-22: not a leak and not a wrong level. TC-H06 uses `length()`, `charAt()` and the `StringIndexOutOfBoundsException` of a bad index, all three of J1b in INTERPRETER_SPEC section 6, like TC-H07 uses only concatenation. The catalog level is the level of the topic. The exception stays for that reason, and INTERPRETER_SPEC section 9 now says so.)
- `MessagesTest`: `(integer) 5.0` now gets the hint "Did you mean Integer?", because `Integer` is a type name now.
- No library was added.
Trace model changes: none (`BoxObj` and the `Prim` type names `byte`, `short`, `float` were already in the model)
Known issues:
- Acceptance (updated 2026-11-22): PASSED on the Pixel 6, reported by the user, with these extra checks: `Double` and `Character` `==` (false, true), the `NullPointerException` and `NumberFormatException` steps, the light theme, and editor font size 20 (which closes the M10 note that size 20 was not named). Before: PENDING, nothing of M11 was seen on the Pixel 6.
- `Float.toString` and `Double.toString` on the phone (ART) can differ from JDK 21 for a few values (section 7 item 8). `Double.parseDouble` accepts what the phone's own runtime accepts; the tests ran on the JDK.
- A `final Integer` variable is not a constant (Java agrees); a `final` primitive still is.
- The narration of a library call does not show the argument values when they are names (`Math.max(a, b) is 7.`). The Throw step does show them (`Integer.parseInt("abc")`).
- Unchanged: `Double.toString` on the phone, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, the M9 and M10 notes about the editor and the Write counter, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M12

## M12: Stage 1, Days 1 to 6 (2026-11-22)
Result: done with notes
Built:
- Six lesson files, `app/src/main/assets/lessons/java/s01/java-s01-l01.json` to `-l06.json`, to the specification of CURRICULUM.md: Day 1 Variables hold values, Day 2 Integer division and remainder, Day 3 double and mixed arithmetic, Day 4 Casting and char, Day 5 Overflow and long, Day 6 Changing variables. Each has 3 or 4 watch segments (Day 6 has 4), 3 predict items, one trace table, one fix and one write phase with 4 or 5 tests and 3 or 4 mutants. All are `body` mode.
- `course.json` lists `s01` ("Foundations") with these six and nothing else. The two Stage 2 development lessons (`java-s02-l12`, `java-s02-l15`) stay on disk, unlisted.
- Warm-ups: Day 2 from Day 1 p1, Day 3 from Day 2 p1, Day 4 from Day 3 p1, Day 5 from Day 3 p2, Day 6 from Day 1 p1 (the sources named in CURRICULUM.md; Day 4 and Day 5 name Day 3 for the item). Day 1 has none.
- Tests: `Stage1LessonsTest` (6: heads and warm-ups, what every watch segment prints, the derived predict answers, the trace-table cells, every Fix fixed by its `fixed` code and failing on its first test, every note and every replay on a step of its own line).
- Tests moved for the new course: the tests that need the two development lessons as a course no longer read `course.json`. `:lesson` has `TestLessons.devCourseText` (used by `LessonValidatorTest`, `LessonJsonTest` and a new test in `LessonAssetsTest` that keeps both lessons passing the validator); `:app` has `DEV_COURSE` and `assetText(path, realCourse)` in `Fakes.kt`, used by `assetLessons()`, `LessonRepositoryTest` and `LessonFileModeTest`. New tests: `LessonAssetsTest.theCourseListsTheSixLessonsOfStageOneInOrder` and `LessonRepositoryTest.theRealCourseListsTheLessonsOfStageOne`.
- Housekeeping asked for with the milestone: TC-H06 (see M11, now explained), the specs brought up to M11's deviations (INTERPRETER_SPEC sections 5 (N32), 6, 7, 9 and 11), and the `==` check of `Double` and `Character` against the JDK: `J1bTest.wrapperBoxingIdentityAndEquals` already had it (`x == y` for two `Double`, `c1 == c2` for two `Character`, in the run that is compared with the JDK), so no test was added.
Tests: `gradlew check :app:assembleDebug`: 564 passed (trace 36, interp-java 193, lesson 156, app 179), build successful. Validator rules V01 to V40 pass for the six lessons, and the real JDK agrees with every program in them (`LessonAssetsTest`).
Deviations from the documents:
- Day 5 mutants: CURRICULUM lists "all-int arithmetic", "result stored in an int first" and "seconds instead of milliseconds". "Stored in an int first" does not compile (`int ms = days * 24L ...`), and a cast placed after the multiplication gives the same outputs as "all-int" (rule V34 forbids two mutants with identical outputs). Built: all-int (`24L` to `24`), wrong-hours (`24L` to `12L`), seconds-only (the `* 1000` removed). The idea of the second one is kept in the Fix phase and in the trace table (`t = a + a` wraps before the long gets it).
- Day 6 mutants: CURRICULUM lists "no temporary variable", "rotates the other way" and "prints without rotating". The last two need three edits (rule V34 allows two). Built: `c = a` instead of `c = t` (the missing temporary: the new a is copied), `b = c;` left out, the values printed in the wrong order, and `a + b + c` printed (the sum). The three-edit mistakes are not mutants; a learner who makes them gets the generic output-shape feedback.
- Day 4 mutants: CURRICULUM's "prints the number (cast missing)" is built as `println('a' + place)` (a number: the `char` result is never cast), "no wrap-around" as `% 26` removed, and `% 25` as listed.
- Day 1 Fix: CURRICULUM names only the planted bug (`"a + b"` in quotes). The story is "print the sum of a and b, then a minus b", so the code has a second line, `System.out.println(a - b);`, which is correct. Day 3, Day 4, Day 5 and Day 6 Fix phases also have a second, correct line (the print), and Day 2 has three lines.
- Day 5 Fix: the 25-day test is first, so the first test of Fix fails and the first run of the buggy code shows the bug (see the M9 note about `fix.viz`). CURRICULUM lists no order.
- Day 2 trace table: CURRICULUM says "the split program; columns for each variable". A `var` column needs the variable to exist at every row (rule V22), so the table is a four-step digit split over variables declared first (`int a = 0;`, `int b = 0;`), columns `n`, `a`, `b`. Day 1, 3, 4, 5 and 6 tables are done the same way (declare first, then rows on the lines that change them).
- No `counterGrid` or `iterationTable` spec is used: Stage 1 has no loops (rule V21). Every `viz` list is `[ { "type": "charGrid" } ]`; the Variables tab is always there (VISUALIZERS section 3).
- Day 6 has four watch segments (the maximum): CURRICULUM item (4), the swap without the spare variable, is its own segment, as (3) is.
- Real course vs development course in tests: see Built. The two development lessons are no longer reached by `course.json`, so a normal install no longer lists Day 24 and Day 27 until M16.
- No library was added. MILESTONES still has M13 and later unchanged.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-24): PASSED on the Pixel 6, run over adb, light theme not checked. Before: PENDING.
- The development lessons are not part of the build's content gate any more, except that `LessonAssetsTest` keeps them passing the validator. Their programs are not compared with the JDK any more (V13 runs on the listed course); they were compared in M6 and M9 to M10.
- The phone has the verification build and progress rows for `java-s02-l12` and `java-s02-l15`. They are ignored (not in the course). A fresh start needs the app data cleared for Day 1 to be the only open lesson with no old warm-up record.
- `Double.toString` on the phone (ART) for `1.6666666666666667` (Day 3's `1, 2, 2` test) and `0.3333333333333333` can differ from JDK 21; the expected output comes from the JDK. Check it on the Pixel 6 (acceptance 3).
- Unchanged: a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, the M9 and M10 notes about the editor, the Write counter and the result page, lint warnings (portrait lock, `allowBackup`, no launcher icon).
Next: M13

## M13: Stage 1, Days 7 to 12 (2026-11-24)
Result: done with notes
Built:
- Six lesson files, `app/src/main/assets/lessons/java/s01/java-s01-l07.json` to `-l12.json`, to CURRICULUM.md: Day 7 Comparisons and logical operators, Day 8 if / else if / else, Day 9 Nested if and braces, Day 10 switch, Day 11 Wrapper types and the ternary operator, Day 12 Stage 1 finale. `course.json` lists all twelve Stage 1 lessons.
- Day 12 is the first `file`-mode Write (inputs `{ "units": ... }`, 7 tests, 4 mutants). Its first Watch segment is a `file` frame (the skeleton). Everything else is `body`.
- Warm-ups: Day 7 from Day 2 p1; Day 8 from Day 7 p1; Days 9, 10, 11, 12 from Day 8 p1 (CURRICULUM names Day 7 for Day 8 and Day 8 for the rest).
- Tests: new `Stage1Days7To12Test` (8: heads and warm-ups, watch outputs, derived predict answers, trace cells, every Fix fixed by its `fixed` code and failing on its first test, every note and replay on a step of its own line, and the Day 12 file-mode run with another starting value for `units` and with `units` missing, which gives H001). `LessonAssetsTest` and `LessonRepositoryTest` now expect twelve lessons.
Tests: `gradlew check :app:assembleDebug`: 572 passed (trace 36, interp-java 193, lesson 164, app 179), build successful. Validator V01 to V40 pass for the twelve lessons and the real JDK agrees with every program (V13).
Deviations from the documents:
- Day 11 Watch (2): CURRICULUM asks for the heap graph with `showStrings`. `heapGraph` is a placeholder until M39, so the viz list is `charGrid` only (the Variables tab is always there). The identity idea is carried by the notes and the output. Add the heap graph to Day 11 w2 and p2 when M39 exists.
- Day 7 Trace: CURRICULUM says program (2) with columns for each half of the condition. A column needs its variable at every row (V22), so the trace program splits the condition into `low`, `high` and `teen` over three ages. Watch (2) keeps the combined `&&` form. Day 7 has a fourth Watch segment (`10 / d > 1 && d != 0`, ends with `ArithmeticException`) as the contrast to segment 3.
- Day 8 Fix: `if (amount >= 100) { discount = 5; }` and `else if (amount >= 500) { discount = 20; }` are written one statement per line so that swapping the two conditions is the whole fix (2 lines). The Day 8 trace has the variable `grade`, so the table has a column that changes.
- Day 9 Trace is the Watch (1) program with a `price` variable. Day 10 Trace is a different program from Watch (2): `total += ...` in each case, so a column changes. Day 11 Trace is a text/number program (`text`, `n`) built on Watch (1)'s idea.
- Mutants: Day 7 has 4 ("only the four test", `&&` for `||`, century allowed, 400 forgotten); the CURRICULUM item "`% 100 == 0`" is built as the missing `!`. Day 8 "loosest first" and "separate ifs" use two edits. Day 9 "`<` instead of `>`" uses two edits (finds the smallest). Day 10 "no default" is built as a default that prints nothing (removing `default:` leaves unreachable code), and "one month in the wrong group" swaps 11 and 12. Day 12 has 4 mutants (the three listed, with "earlier tiers forgotten" for the top tier and for the second tier).
- Day 11 "joins the texts" is `Integer.parseInt(a + b)` (the other form does not compile); it crashes on `"-3", "-4"`, which is a failing test like any other.
- Day 12 Predict and Trace are not specified in CURRICULUM. Built as a two-tier calculation, a division and remainder item, and a ternary item.
- No library was added. No engine code was changed.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-24), run over adb on the Pixel 6 with the `-PunlockAll=true` build: (a) Learn lists Days 1 to 12 in order, "0 of 12 passed". (b) Day 7 played with the unlock-all build: warm-up from Day 2, four Watch segments with their notes, Predict (a wrong answer gave its explanation and replay), Trace (a wrong cell gave its column note), Fix (buggy code 1 of 3, fixed code all 3), Write (the "only the four test" mutant gave its message, a correct solution gave "Lesson passed"). (c) Day 12 Write: editor completely empty; a program using `n` gave "The tests need a variable named units declared in main."; a correct program with `int units = 5;` passed all seven tests; the warm-up (wrong answer) played the Day 8 review. Day 10 and Day 11: Watch notes shown at their steps, a correct solution passed Write.
- NOT checked: a normal build (nothing was played with the real gating, so "Day 7 locked until Day 6 passes" and the first-new-lesson play on a normal build are open); the light theme; Predict, Trace and Fix of Days 8 to 12 (only on the JVM: `Stage1Days7To12Test` and the validator); Write of Days 8 and 9 on the phone; the Day 12 Watch segment 2.
- `Double.toString`-style differences between ART and JDK do not appear in these lessons (no doubles).
- Unchanged: the M9 and M10 notes about the editor, the Write counter and the result page, a skipped name in a longer `&&`/`||` expression, long values in `Event.Condition.evaluated`, rule 8 of `VizAutoSelect`, no scroll bar on a large grid, lint warnings.
Next: M14 (built; see its entry)

## M14: Stage 2, Days 13 to 18 (2026-11-25)
Result: done with notes (device acceptance partly run, see Known issues)
Built:
- Six lessons, `app/src/main/assets/lessons/java/s02/java-s02-l01.json` to `-l06.json`: Day 13 while, Day 14 Adding up in a loop, Day 15 for, Day 16 Counting down and stepping, Day 17 do-while, Day 18 break. 3 Watch segments, 3 Predict items, one Trace table, Fix and `body` Write (4 or 5 tests, 3 mutants) each. `course.json` lists them as stage `s02` "Loops". Day 13 w3 and Day 16 w3 are `ends: "limit"`. Every Watch uses `iterationTable` plus `charGrid`.
- Warm-ups (all different items): Day 13 from Day 7 p2, Day 14 from Day 13 p1, Day 15 from Day 14 p1, Day 16 from Day 15 p1, Day 17 from Day 13 p2, Day 18 from Day 15 p2.
- Tests: `Stage2Days13To18Test` (8: heads and warm-ups, watch outputs, both endless segments stop at 200 steps, derived predict answers, trace cells, every Fix fixed and failing its first test, Day 13 Fix gives the `infinite-loop` explanation, every note and replay on a step of its own line). `LessonAssetsTest` and `LessonRepositoryTest` expect 18 lessons.
- Session items asked for with the milestone:
  1. Predict bug: the "Correct." line stayed above the next question. The line is removed (Predict and Trace; `solved` removed from `PredictUi`/`TraceUi`, `SolvedLine` and the `lesson_correct` string deleted). A new question shows no result.
  2. Separate check app: `-PdeviceCheck=true`, or any `-PunlockAll=true` build, gets application ID `com.javavisual.app.check` and the name "JavaVisual Check" (`applicationIdSuffix`, manifest placeholder `appLabel`). The normal build is unchanged. CLAUDE.md (rule 7, commands), MILESTONES.md (commands, device-check paragraph, M5 steps 5 and 8, acceptance line of the content milestones, Checkpoint A) and ARCHITECTURE.md section 7.2 record it, and that Room schema changes need real migrations (none exist yet; the DB is version 1 and has no destructive fallback).
  3. Warm-ups: Days 6, 7, 10, 11 and 12 changed so that no two lessons share an item. `warmupOk: true` added to Day 1 p2, Day 7 p2, Day 8 p2 and p3. Rule added to LESSON_FORMAT section 4; checked by `LessonAssetsTest.noTwoLessonsOfTheCourseShareAWarmUpItem`.
  4. M39 acceptance in MILESTONES now includes switching Day 11 Watch 2 and Predict p2 to the heap graph with `showStrings`.
Tests: `gradlew check :app:assembleDebug`: 581 passed (trace 36, interp-java 193, lesson 173, app 179), build successful. Validator V01 to V40 pass for the 18 lessons and the real JDK agrees with every program (V13).
Deviations from the documents:
- Day 12 warm-up: CURRICULUM says Day 8. Day 8 has only three predict items and Days 9, 10, 11 use them, so Day 12 takes Day 10 p1. Day 6 takes Day 1 p2 and Day 7 takes Day 2 p2 (same lessons as CURRICULUM, other items).
- Day 18 Watch 1 and 2 use n = 21, not 91: the no-`break` loop over 91 needs more than 200 steps (V12). The Trace table uses n = 35.
- Day 18 Trace has a variable `r` (`int r = n % i;`) because a column must be a variable (V22); rows are lines 6 and 8.
- Day 17 Fix and Write are the same task (digits of n), as CURRICULUM lists them.
- Day 15 p3 and Day 16 p3 are not `warmupOk`; Day 14 p3 and Day 17 p3 likewise. Mutants whose idea needs three edits were made one or two edits ("Liftoff inside the loop" is a two-line mutant; "plain while" in Day 17 is two lines).
- No library added. No engine code changed. The only app code change is the Predict/Trace fix and the build script.
Trace model changes: none
Known issues:
- Acceptance (updated 2026-11-25), run over adb on the Pixel 6 in the separate check app only (`com.javavisual.app.check`; its data was cleared once, the normal app was not touched). PASSED: (a) locked build, fresh: Day 1 open, Days 2 to 12 and 13 to 18 locked (M13's lock item); Learn lists Stage 2 "Loops" with Days 13 to 18 in order, "0 of 6 passed"; (b) light theme set in Settings and shown on Learn, the Day 13 warm-up page and Watch (M13's theme item); (c) with the unlock-all build installed over it: Day 13 opens with the warm-up from Day 7, a correct answer goes straight to Watch, the iteration table shows, Part 3 stops by itself at step 200 of 200 with "Stopped after 200 steps. This loop does not end."; Day 13 Fix, Run on the buggy code: 1 of 3 tests pass and "The program did not stop. i <= n never becomes false. Nothing in the loop changes it."
- NOT checked on the phone: playing Day 13 from start to "Lesson passed" (Predict, Trace, Write typed on the phone); the other new lessons (Days 14 to 18) in Watch and Write; the Day 13 Watch note at step 30 of Part 3; the dark theme was only seen on Learn and Settings.
- The phone still has the old `com.javavisual.app` (installed earlier as a verification build, holds verification data). It was not touched. Before the first real use, uninstall it once yourself, then install the normal build.
- Unchanged: the M9 to M13 notes, lint warnings.
Next: M15

## M14b: On-device check (2026-11-26)
Result: done with notes
Built:
- `InterpreterOnDeviceTest` (`app/src/androidTest`): runs every catalog `run` case of the implemented levels, every program of every lesson file (Watch, Predict, Trace, Fix `code` and `fixed`, Write `solution` and each mutant, each with each test, with the app's limits, options and file-mode inputs) and the 34 catalog cases that must be rejected, through the interpreter on the phone, and compares output, how the run ended, and the exception message with the real JDK's. All mismatches are listed in the failure and in logcat (tag `JavaVisualCheck`). The test fails at once unless it runs in `com.javavisual.app.check`.
- `:lesson:generateDeviceCheckData` (desktop, `DeviceCheckGenerator` in the `:lesson` test sources): reads `docs/catalog` and the lesson assets, runs each program under the real JDK (JDK 21.0.6, Oracle) and writes `lesson/build/devicecheck/devicecheck.json`, which `:app:packageDeviceCheckData` puts in the test APK's assets. 727 programs (48 catalog, 679 lesson, after removing repeats: 756 uses) and 34 rejected cases. Reference: 722 JDK, 5 desktop interpreter (programs stopped by a step limit, which the JDK cannot run: TC-C15, Day 13 w3 and Fix code f1 and f2, Day 16 w3).
- Gradle guard: `connected*` and `install*AndroidTest` tasks fail without `-PdeviceCheck=true` or `-PunlockAll=true`, when the task graph is built (before any task runs) and again in the task. Checked with `--dry-run`: refused without the property, accepted with it. So connected tests only ever install, run and remove the check app.
- `check` now also compiles the on-device test (`compileDebugAndroidTestKotlin`).
- `LessonValidator.CheckedProgram` has `request` and `Result` has `limited` (additive, engine behaviour unchanged). `IMPLEMENTED_LEVELS` and `SPECIAL_LIMITS` moved from `CatalogTest` to `CatalogParser` (one list for `CatalogTest` and the generator; spec text updated).
- Docs: CLAUDE.md (commands, the `svc power stayon` rule, connected-test rule), MILESTONES.md (this entry, commands, a standing on-device acceptance for every milestone from M15, content acceptance item (d)), ARCHITECTURE.md section 2 (tests row), INTERPRETER_SPEC.md (where `IMPLEMENTED_LEVELS` is).
Tests: `gradlew check :app:assembleDebug`: 581 passed (trace 36, interp-java 193, lesson 173, app 179), build successful. No unit test was added: the milestone's test is the on-device one.
On-device result, Pixel 6, Android 17 (API 37), run 2026-11-26 with `gradlew :app:connectedDebugAndroidTest -PdeviceCheck=true`: 2 tests passed (the check-app guard and the comparison), **0 of 761 programs differ** (727 run, 34 rejected). The cases that were feared are among them and agree: `0.30000000000000004` (TC-A10), `1.100000023841858` (float widened, TC-A21), `1.6666666666666667` and `0.3333333333333333` (Day 3 tests), `3.6666666666666665`; 41 programs print a decimal number, 7 of them with ten or more decimals. Mismatches: none, so nothing is listed here.
Negative control: three expectations in `devicecheck.json` were edited (one output, one exception message, one limit program) and the test was run again with `-x :lesson:generateDeviceCheckData`: it failed and named all three with expected and actual text. The file was then restored and the test passed again. After each run the phone held only `com.javavisual.app` (check app and test package removed).
Deviations from the documents:
- ARCHITECTURE.md section 2 said "no instrumented tests are required". Now one exists, by the user's request; the row is updated.
- Two libraries beyond section 2, needed to run an instrumented test, in the test APK only: `androidx.test:runner` 1.7.0 and `androidx.test.ext:junit` 1.3.0 (stable; newer ones are alpha). They are in `libs.versions.toml`.
- Exception messages of `NullPointerException` and `ClassCastException` are not compared (the interpreter's wording is its own, as in `CatalogTest` and V13). No program of the data ends in either, so nothing is skipped today.
- Generated data is not committed: it is built from the catalog and lessons each time they change (up to date otherwise; about 1 minute on the desktop).
- The two development lessons that stay on disk (Day 24 and Day 27) are included, although `course.json` does not list them.
Trace model changes: none
Known issues:
- The comparison covers what the catalog and the lessons contain. A library call no lesson prints today is not checked until a lesson or catalog case uses it; that is why the run is part of every later acceptance.
- Android 17 only. ART's number formatting on an older Android could differ; the phone is the only target.
- The check app is uninstalled by the connected-test task after each run, so its data (progress of any earlier check) is gone. That is allowed for the check app; the learner's app was not touched.
- Unchanged: the M9 to M14 notes, lint warnings.
Next: M15

## M15: Stage 2, Days 19 to 23 (2026-11-26)
Result: done with notes (device acceptance partly run, see Known issues)
Session decisions applied first:
- ARCHITECTURE.md section 2: `androidx.test:runner` 1.7.0 and `androidx.test.ext:junit` 1.3.0 recorded as approved test-only libraries.
- Rule for on-device mismatches (CLAUDE.md, MILESTONES.md standing acceptance, M14b "Done when" marked superseded): fix the interpreter so the phone matches the JDK, add a test, log it here. Never edit the JDK data, skip a program, or add an exception. If the fix is bigger than the milestone, stop and report. This run found no mismatch, so no fix was needed.
Built:
- Five lessons, `app/src/main/assets/lessons/java/s02/java-s02-l07.json` to `-l11.json`: Day 19 continue, Day 20 Counting and flags, Day 21 Two variables that change together, Day 22 Products and powers, Day 23 Loops that stop on a value. `course.json` lists Stage 2 as Days 13 to 23. Day 19 w3 is `ends: "limit"`.
- Warm-ups (all unused items): Day 19 from Day 18 p1, Day 20 from Day 14 p2, Day 21 from Day 14 p3, Day 22 from Day 5 p1, Day 23 from Day 18 p2.
- Tests: new `Stage2Days19To23Test` (8: heads and warm-ups, watch outputs, the endless segment stops at 200 steps, derived predict answers, trace cells, every Fix fixed and failing its first test, Day 19 Fix gives `infinite-loop`, every note and replay on a step of its own line). `LessonAssetsTest` and `LessonRepositoryTest` expect 23 lessons / Stage 2 of 11.
Tests: `gradlew check :app:assembleDebug`: 589 passed (trace 36, interp-java 193, lesson 181, app 179), build successful. Validator V01 to V40 pass for the 23 lessons and the real JDK agrees with every program (V13).
On-device JDK check, Pixel 6, Android 17, `connectedDebugAndroidTest -PdeviceCheck=true`: 2 tests passed, **0 of 938 differ** (904 programs: 895 against the JDK, 9 against the desktop interpreter because a step limit stops them; plus 34 rejected cases). After the run only `com.javavisual.app` remained from the test; screen lock restored (`stayon false`).
Deviations from the documents:
- Day 19 Trace: columns `i`, `skip` (a boolean in the program), `total`, not "printed or skipped" (a column must be a variable, V22).
- Day 19 Fix is "count numbers 1 to n that are not multiples of 5" (a `count` program), so that moving `i++` above the `if` is a 2-line fix that keeps the output defined.
- Day 20 Write: mutant "two separate ifs" is built as `counted-twice` (one line); a fourth mutant `starts-at-0` added.
- Day 21: Write mutant "counter starts at 1" gives the same outputs as "condition n > 0" on every test (V34), so it is replaced by "n > 2" (one halving too few). Day 21 Watch 3 is wrong from round 1, not round 2. Day 21 has two Trace tables (program 2, then program 1 with a = 1, b = 100).
- Day 22 Fix is a product 1..n starting at 0 (CURRICULUM's Fix and Write would be the same task); Write is b to the power e as specified.
- Day 23: Trace column is `rounds` (not the condition's result, V22). Fix is the powers of 3 (so Fix differs from Write). Write is as specified and is close to Watch 2 (same loop, other number); the quality bar item 7 ("new problem") is only weakly met. Said here, not changed.
- No library added beyond the two approved. No engine code changed.
Trace model changes: none
Known issues:
- Acceptance run over adb on the Pixel 6 in the check app only (the normal app was not touched). PASSED: (a) locked build, fresh: Learn lists Stage 2 "Loops" with Days 13 to 23 in order, "0 of 11 passed"; (c) unlock-all build: Day 19 opens with its warm-up (Day 18 p1), a correct answer goes to Watch, Part 1 shows the code, the iteration table and the player (28 steps), Part 3 stops by itself with "Stopped after 200 steps. This loop does not end."
- NOT checked on the phone: playing Day 19 from start to "Lesson passed" on the locked build (Predict, Trace, Fix, Write typed by hand); Watch, Predict, Trace, Fix and Write of Days 20 to 23 (JVM tests and the on-device interpreter run only); the Day 22 Watch 3 notes at steps 31 and 32; the light theme; text running past two lines on screen for the new notes.
- The normal `com.javavisual.app` still holds old verification data (see M14); uninstall it yourself before real use.
- Unchanged: the M9 to M14b notes, lint warnings.
Next: M16

## M16: Stage 2, Days 24 to 29 (2026-11-26)
Result: done with notes (device acceptance partly run, see Known issues)
Built:
- Four new lessons, `app/src/main/assets/lessons/java/s02/java-s02-l13.json`, `-l14.json`, `-l16.json`, `-l17.json`: Day 25 Where the line break goes, Day 26 Using both counters, Day 28 An inner loop that shrinks, Day 29 Two inner loops in one row. Days 24 (`-l12`) and 27 (`-l15`) are listed in `course.json` again; Stage 2 is now Days 13 to 29 (17 lessons, 29 in the course). Every Watch segment of the six lessons has a `counterGrid`.
- Warm-ups (all items unused elsewhere): Day 24 from Day 15 p3, Day 25 from Day 24 p2, Day 26 from Day 24 p3, Day 27 from Day 24 p1 (unchanged), Day 28 from Day 27 p1, Day 29 from Day 28 p1. Day 15 p3 got `warmupOk: true` (a `text` item with a `review`), because Day 15's p1 and p2 are Day 16's and Day 18's warm-ups. Day 27 p2 stays free for Day 30.
- Tests: new `Stage2Days24To29Test` (9: heads and warm-ups, the grid in every Watch segment, watch outputs, derived predict answers, trace cells, every Fix fixed and failing its first test, the generic explanation of Day 25's Fix (`extra-line-breaks`) and Day 29's (`spacing-only`), every mutant of all six lessons recognised with its own `why`, every note and replay on a step of its own line). Counts now: `LessonAssetsTest`, `LessonRepositoryTest` expect 29 lessons / Stage 2 of 17.
- Test fixtures: the two-lesson fixture course (Days 24 and 27, used by the validator, grader, JSON and app tests) has Day 24 as its first lesson, which now has a warm-up. `TestLessons.devLessonText` and the app's `assetText` read Day 24 without its `warmup` line for the fixture course only; the real course uses the file as it is. `DeviceCheckGenerator` no longer validates the fixture course separately (Days 24 and 27 are in the real course again).
Tests: `gradlew check :app:assembleDebug`: 598 passed (trace 36, interp-java 193, lesson 190, app 179), build successful. Validator V01 to V40 pass for the 29 lessons and the real JDK agrees with every program (V13).
On-device JDK check, Pixel 6, Android 17, `connectedDebugAndroidTest -PdeviceCheck=true`: 2 tests passed, **0 of 1073 differ** (1039 programs: 1030 against the JDK, 9 against the desktop interpreter because a step limit stops them; plus 34 rejected cases). After the run only `com.javavisual.app` was left; screen lock restored.
Deviations from the documents:
- Day 26 Watch: CURRICULUM item (3) "printing only `i`, then only `j`" is two segments (w3 only `i`, w4 only `j`), because `counterGrid` follows one nest and the contrast is one change each. Day 26 has four segments.
- Day 26 Fix is an addition table (bug `i + i`) and not `i * i`: Write is the multiplication table, so a Fix on the same program would be the Write task. The idea of the bug (the same counter used twice) is the one CURRICULUM names.
- Day 28 Watch (1) and (2) put the count in a variable (`int stars = n - i + 1;`, then `n - i`) so the table of row against stars can be shown (`iterationTable` over the outer loop). The Fix and Write use the formula in the loop header. Day 28 Trace has two columns (`i`, `stars`) and not "the output line": the row step cannot be after the inner loop and before `println`, so the line is always empty there (V22 also needs a variable). Day 28 Fix prints the digit `i` (not stars), so it is not the Write task; the bug is `n - i`.
- Day 29 Write mutants: "spaces after the stars" cannot exist. With trailing spaces ignored its output equals "no spaces" (V34). Built as `spaces-stop-early` (`s < n - i`) and `stars-use-n` besides `spaces-to-i` and `no-spaces`. Day 29 Fix prints the digit `i` right-aligned (not the Write task); the bug is the one CURRICULUM names. Day 29 Watch (2) uses the two counts as variables (`spaces`, `stars`) for the table; Watch (1) and (3) are as specified.
- Day 25: Fix is a dot grid (not the Write task), bug as specified (`println` inside the inner loop). Write has a fourth mutant, `break-before-row` (the line break comes before the row). Day 25 Trace: columns `i`, `j`, the output line, one row per `print`.
- Day 25 to 29 Write tests: Day 25 has five (the four specified and `3, 4`); the others have the tests CURRICULUM lists.
- Mutant counts: Day 25 four, Day 26 four, Day 28 four, Day 29 four (CURRICULUM lists three each; one more each, all different outputs).
- No library added. No engine code changed. Only test code and the generator were touched (fixtures, counts).
Trace model changes: none
Known issues:
- Acceptance run over adb on the Pixel 6 in the check app only (the normal app was not touched; its data and version are as before). The check app was installed with `-PunlockAll=true` and its data cleared first. PASSED: (a) Learn lists Stage 2 "Loops" "0 of 17 passed" with Days 24 to 29 in order, correct titles and day numbers; (b) Day 25 played from start to "Lesson passed" (warm-up from Day 24 with a correct answer, Watch with the note at step 12, Predict with a wrong answer giving its explanation and replay at the `println` step and the right answers (choice, text, typed grid), Trace with a wrong cell giving the column note and then the full table, Fix on the buggy code (1 of 3, "too many line breaks"), fixed by moving `println` (3 of 3, `bugWhy` shown), Write typed on the phone (the solution passed; "Lesson passed", "Next lesson: Day 26")); (c) Day 29: warm-up from Day 28 p1, Part 2 opened (59 steps), Part 3 at its last step with the grid showing the triangle (38 steps).
- NOT checked on the phone: Day 25 played on the **locked** build (the lesson is reached by passing Days 1 to 24, so the unlock-all check app was used: "Day 25 locked until Day 24 passes" is untested); Days 26 and 28 (any phase); Day 29 Predict, Trace, Fix and Write; Day 29 Watch Part 1 and the `iterationTable` of Part 2 (not looked at); the Day 25 wrong-answer replays of Predict 2 and 3 and of Trace beyond the column note; Day 25 mutant feedback in Write; the light theme; Days 24 and 27 on the phone since they were re-listed.
- Seen while playing, not changed: the typed grid of Predict with the keyboard open shows only three rows, so row 1 of a four-line answer scrolls out of view (the answer was accepted); Write's two prompt lines run to three lines on the phone when the first line wraps. Both are for M17's sweep (text running past two lines) or the checkpoint.
- The check app (`com.javavisual.app.check`, unlock-all build, Day 25 passed) is still installed on the phone. The normal `com.javavisual.app` still holds old verification data (see M14); uninstall it yourself before real use.
- Unchanged: the M9 to M15 notes, lint warnings.
Next: M17

## M17: Stage 2, Days 30 to 32 (2026-11-26)
Result: done with notes (device acceptance mostly run; the phone locked itself during the sweep and was finished after it was unlocked, see Known issues)
Built:
- Three lessons, `app/src/main/assets/lessons/java/s02/java-s02-l18.json`, `-l19.json`, `-l20.json`: Day 30 break and continue inside nested loops (4 Watch segments, the last with `break outer`), Day 31 Counting pairs, Day 32 Stage 2 finale: primes up to n (the `file`-mode Write). `course.json` lists Stage 2 as Days 13 to 32: 20 lessons, 32 in the course. Stage 2 is complete.
- Warm-ups (all unused items): Day 30 from Day 18 p3, Day 31 from Day 27 p2 (kept free in M16), Day 32 from Day 30 p1. Day 18 had no unused `warmupOk` item (p1 is Day 19's, p2 is Day 23's), so Day 18 p3 (a `choice`, review `w3`) got `warmupOk: true`, as LESSON_FORMAT section 4 allows.
- Write prompt sweep (M17 request): on the phone the first line of Day 25's Write prompt, "Print rows lines. Each line shows the numbers 1 to cols," (56 characters), ran to a second line, so the two prompt lines showed as three. Every Write prompt line of Days 13 to 29 that was 51 characters or longer was shortened (the old lines ran to 89 characters; lines of 51 to 55 were included to leave a margin under 56). Files: Days 13, 14, 15, 16, 17, 18, 19, 20, 22, 24, 25, 26, 27, 28, 29. Only the `prompt` arrays changed; the meaning is the same, some prompts now have more, shorter lines (at most 4). The new lines of Days 30 to 32 follow the same limit. No prompt line of Stage 2 is now longer than 50 characters.
- `Stage2Days30To32Test` (10): heads and warm-ups, watch outputs, derived predict answers, trace cells, every Fix fixed and failing its first test, Day 30's Fix gives `output-too-long`, every mutant recognised with its own `why`, Day 30 Write also accepts the flag solution (not only the label), every note and replay on a step of its own line, and the prompt line limit (50 characters) for every Stage 2 lesson. `LessonAssetsTest` and `LessonRepositoryTest` expect 32 lessons / Stage 2 of 20.
- Docs: `docs/FEEDBACK.md` created with the Checkpoint A headings and two known items for M18 (the typed-grid Predict showing three rows with the keyboard open, seen on Day 25; Day 23's Write being close to its Watch 2). `LESSON_FORMAT.md`: the `prompt` row of section 9 states the 50-character line rule, and the model lesson (Day 27, section 13, which a test compares with the asset) has its shortened prompt.
Tests: `gradlew check :app:assembleDebug`: 608 passed (trace 36, interp-java 193, lesson 200, app 179), build successful. Validator V01 to V40 pass for the 32 lessons and the real JDK agrees with every program (V13).
On-device JDK check, Pixel 6, Android 17, `connectedDebugAndroidTest -PdeviceCheck=true` (screen kept on with `svc power stayon usb`): 2 tests passed, **0 of 1191 differ** (1157 programs: 1148 against the JDK, 9 against the desktop interpreter because a step limit stops them; plus 34 rejected cases). The lessons were not changed after this run. After the run only `com.javavisual.app` was installed; the check app was then installed again with `-PunlockAll=true` for the sweep.
Deviations from the documents:
- Day 30: the Write solution uses a label (`outer: ... break outer;`) and a result string, which CURRICULUM allows ("a flag or a label"); a learner's flag solution passes (tested). Mutants: CURRICULUM's "j starts at 1" gives the same output as the solution on every test (a pair with j < i is found earlier as (j, i)), so it is `j-after-i` (j starts at i + 1, misses i = j); "none printed even when a pair was found" does not exist in a result-string solution, so it is `none-lost` (the default answer is empty); `inner-break-only` and `outer-stops-early` added. Fix is "first pair that adds up to target, j from 1, no `none`", with the bug as specified (the outer loop never checks `found`); it is not the Write task. The fixed code has the one-line `if (found) break;` so that the fix is one line (V32). Trace: columns `i`, `j`, `printed` (a count of lines printed so far; a column must be a variable, V22), one row per inner check, 9 rows.
- Day 31: Fix is "count the pairs i < j where j is a multiple of i" (bug `j = i`), not the Write task. Write mutants: `j-starts-at-i`, `j-starts-at-1`, `counts-odd-sums` as specified, plus `product-not-sum` (four, not three). Predict p3 is `j = i` with n = 6 (21 visits, a text answer), so it does not preview Write.
- Day 32: Fix counts the primes (bug as specified: the flag is declared before the outer loop), not the Write task. Write mutants: CURRICULUM's "inner loop starts at 1" and "inner loop runs up to the number itself" give the same output on every test (no prime is ever printed), so only `inner-reaches-c` is kept; `starts-at-1` (the outer loop, prints 1) and `outer-stops-early` added. Watch has the two segments of CURRICULUM. Predict p2 and p3 are `text` items (one wrong answer each): no second believable wrong choice exists for them.
- Day 30 Watch uses the counter grid in all four segments; Day 31 Watch too; Day 32 Watch uses the iteration table and (segment 2) the grid.
- Quality bar item 7 for Day 31: Write (even sums of pairs) is close to the Fix and Predict p3, only weakly new. Said here, not changed.
- Prompt sweep: Stage 1 was not part of the request. 13 prompt lines of Days 3, 4, 6, 7, 8, 9, 10, 11 and 12 are longer than 50 characters (the longest is 94, Day 10) and may wrap on the phone; the rule is tested for Stage 2 only.
- No library added. No engine code changed.
Trace model changes: none
Known issues:
- Sweep over adb on the Pixel 6, check app only (unlock-all build, where the phase chips jump straight to a phase): for each of Days 13 to 32 the Write prompt (all 66 lines), the first Predict item's prompt (20) and, where the answer is a choice, the feedback of its first wrong answer (15), and every Watch note of 70 characters or more (9 of the 11 reached) were measured by the height of their text on screen. **None runs past two lines.** The Write prompt lines are all one line, Day 25's included (the longest measured is 47 characters). The longest notes measured, 75 to 79 characters, take two lines; the longest note in the course is 85 characters. Days 30 and 31 were also measured note by note, all of them (two lines at most).
- NOT measured on the phone: the Watch notes shorter than 70 characters of the other lessons (159 notes in all; 11 are 70 or more, one not reached: Day 22 Watch 3); the wrong-answer feedback of the Predict items whose answer is typed (Days 14, 17, 20, 22, 32); the narration under the code; the light theme. That notes under 70 characters fit in two lines is an inference from the longer ones that did, not a check.
- Run after the phone was unlocked again (same day, check app, no code changed): **Day 30 played over adb to "Lesson passed"** in the unlock-all check app. Watch (done earlier in the session), Predict 3 of 3 answered (choice, text 9, choice), Trace (9 rows typed, accepted), Fix (typed `if (found) break;` after the inner loop, "All tests passed" with the bug explanation), Write (the label solution typed in, one Run: "Lesson passed", "Next lesson: Day 31 · Counting pairs", the learner's code shown beside the lesson's solution), and the Learn list then showed Day 30 ticked. The four Write prompt lines of Day 30 are one line each. Acceptance (a) (the Learn list) and the Day 30 playthrough are done. Day 31 and Day 32 were not played through.
- Day 32 Watch measured on the phone (check app): both parts stepped through, notes read by their height. 5 of its 6 notes seen, 1 to 2 lines each (the longest, 71 and 67 characters, take two lines); the sixth ("4 % 2 is 0, so prime falls to false for 4.", 41 characters) was stepped past and not read. Day 32's Write prompt (4 lines) and first Predict prompt are one line each. The note box sits under the step card and, in part 2, the box above it is two lines high whatever its text; neither overflows.
- NOT run: acceptance (b) and (c) as the learner sees them. A locked-build run (Days 1 to 29 must be passed first) was not made at all: "Day 30 locked until Day 29 passes" is untested. The check app now has Day 30 passed (unlock-all build, its own data).
- Not repeated after the sweep: the negative control of M14b. The gate and the on-device check were run before the sweep, and no code or lesson file changed afterwards (only this file).
- The sweep script once left the check app (a Back keypress too many) and tapped in the phone's Google app, on an empty "Notifications" page: nothing was changed there. The check app (`com.javavisual.app.check`, unlock-all build, no lesson passed in it) is still installed. The normal `com.javavisual.app` was not touched; it still holds old verification data (see M14); uninstall it yourself before real use.
- Unchanged: the M9 to M16 notes, lint warnings.
Next: Checkpoint A (no building: use the app for a week, keep `docs/FEEDBACK.md`), then M18

## M18 part 1: Checkpoint fixes, app and engine (2026-12-08)
Result: done with notes (parts 2 and 3, the lesson and document changes, are later sessions; no lesson file was changed)
Built:
- (a) Right answers in Predict and the warm-up (choice, typed and grid): the question stays on screen, the answer is marked right in green with a check mark ("✓ Correct"), the other choices and the typed field or grid are locked, and a Next button replaces Check. The item is saved as done the moment it is answered (Predict: item progress and, after the last item, the phase; warm-up: the warm-up result and the attempt, as before), so closing the app before Next loses nothing: Predict reopens on the next unanswered question, a lesson whose warm-up was answered reopens on Watch. Each question opens with nothing selected or marked (the mark is cleared when the question changes, which also covers the M14 bug). Wrong answers are unchanged. Trace still moves on at once (not in the request). Files: `LessonViewModel.kt` (`PredictUi.solved`, `WarmupUi.solved`, `nextQuestion()`, `nextAfterWarmup()`), `PredictPhase.kt`, `WarmupPhase.kt`, `LessonScreen.kt`, `CharGridViz.kt` (`CharGridInput(correct = true)`), `CodeColors.kt` (`correct`, `correctContainer`, `onCorrectContainer`, light and dark), `strings.xml` (`predict_correct`).
- (b) N33: `==` and `!=` between two objects (wrappers, `String`, neither side `null`) say whether both sides are the same object: Day 11 now reads "x == y is true: x and y are the same Integer object." and "p == q is false: p and q are two different Integer objects." (`ExprEval.identity`, `Narrator.identity`).
- (c) N34: a calculation with two or more arithmetic or comparison operators shows the working one operator at a time, in Java's order, with Java's result at each step (ints overflow as Java's do, `char` and casts show the value they gave). Day 12 line 10 reads "25 + (kg - 10) * 4 is 25 + (12 - 10) * 4 = 25 + 2 * 4 = 25 + 8 = 33. cost changes from 0 to 33." (95 characters). Limit `Narrator.WORKING_MAX = 100`: measured on the Pixel 6 (1080 x 2400, 420 dpi, font scale 1.0), a 100-character line takes two lines of the narration bar with about 13 characters to spare on the second. Fitting order: with `<source> is` in front, then without it, then the one-line form as before. `&&`, `||`, `!`, `?:`, `++`, `--`, assignments, calls, joined text and object `==` keep the one-line form. `Calc`, `Event.Condition` and the trace are unchanged (`Explain` is internal to `:interp-java`).
- (d) The typed grid (Day 25 p3): while the keyboard is open the grid gets the height of every answer row plus two (at least 60 % of the space, at most all but the header), so all four rows of Day 25's answer show at once; longer answers scroll inside the grid and every row stays reachable (`PredictPhase.GridQuestion`, `gridInputHeight`).
- (e) Two snippet keys on the symbol row, after Tab: `println` inserts `System.out.println();`, `print` inserts `System.out.print();`, each with the cursor between the brackets, replacing a selection, and undone in one step even in the middle of typing (`EditorState.insertSnippet`, `SymbolRow`, `JavaRuntime.editorProfile.snippetKeys`). Content description "Insert System.out.println();".
- (f) `CLAUDE.md` and the MILESTONES.md commands: `adb shell svc power stayon usb` before a session's first device step of any kind, `stayon false` after its last.
- Docs: INTERPRETER_SPEC section 5: the rule line states the 100-character working limit; rows N33 and N34 added.
- Tests: NarratorTest (Day 12 line 10 exactly; overflow, char, cast, minus sign, if, loop and wrapper cases; forms kept for `&&`, `?:`, `++`, calls and joined text; working shortened, then left out; every working line within its limit; N33 with names, other sides, `!=`, Strings), EditorStateTest (the two Java keys, cursor between the brackets, a selection replaced, one undo step mid-typing), LessonViewModelTest (right answer marks the item done and Next brings the next one; a solved question takes no other answer; wrong answer marks nothing; leaving a solved question forgets the mark; closing before Next loses nothing; the same three for the warm-up).
Tests: `gradlew check :app:assembleDebug` (run with `--rerun-tasks`): 623 passed (trace 36, interp-java 198, lesson 200, app 189), build successful.
On-device JDK check, Pixel 6, Android 17, `connectedDebugAndroidTest -PdeviceCheck=true` (screen kept on): 2 tests passed, **0 of 1191 differ** (1157 programs plus 34 rejected cases). The expectations were generated with Eclipse Adoptium 21.0.13.1 (M14b used Oracle 21.0.6); every program agreed. Afterwards only `com.javavisual.app` was installed; the check app was installed again with `-PunlockAll=true` for the checks below.
Checks on the Pixel 6 over adb, check app (unlock-all), no code changed during them:
- (a) Day 11 warm-up (typed, `5`): green outline, ✓, "Correct", Next; typing more did not change the field; Next went to Watch part 1. Day 12 warm-up (choice, "two / three"): the option green with ✓, the others dimmed; tapping another did not select it; Next went to Watch. Day 25 Predict: a wrong choice gave the explanation with "Show replay" and "Try again" as before, nothing marked; the right choice was marked with Next. Force-stop before Next and reopen: Predict opened on Question 2, empty. Question 2 (typed `4`) marked; Next opened Question 3 empty and unmarked. Question 3 (grid) marked green with "✓ Correct" and Next; a tap on the locked grid did not open the keyboard; Next went to "Predict is complete". Returning to Question 1 and 3 showed them unmarked; a right answer on Question 1 and the bottom Next gave "Predict is complete".
- (b) Day 11 Watch part 2, steps 4 and 7: the two N33 lines above, two lines each.
- (c) Day 12 Watch part 2, line 10: the working above, in two lines. Lab: `a - 2 * 3 + b` gave the full working ("a - 2 * 3 + b is 12 - 2 * 3 + 30 = 12 - 6 + 30 = 6 + 30 = 36. New variable t holds 36."), `a * 4 + b / 2 - 7` the form without `<source> is` (91 characters), and `a * b + b * a - a / 3 + b * 7 - 1` the one-line form (the working does not fit); all three two lines high.
- (d) Day 25 Question 3 with the keyboard open: all four rows of "Row 1 / 123 / Row 2 / 123" shown together; with six lines typed, four rows show and dragging the grid brings row 1 back.
- (e) Day 25 Write and the Lab: both keys shown after Tab; `print` then typing `j` gave `System.out.print(j);`; Undo removed `j`, the next Undo the whole snippet, Redo brought it back whole. `ab`, the `println` key, then `c`: Undo removed `c`, then the whole snippet, then `ab`.
Feedback items (docs/FEEDBACK.md):
- Multiple-choice questions, a right answer with no sign: **fixed** (a), for choice, typed and grid answers, Predict and warm-up.
- Day 11 Watch part 2, `==` on Integer objects: **fixed** in the narration (b). The lesson's notes are unchanged (part 2 or 3 may change them).
- Day 12 Watch part 2 line 10: **fixed** (c).
- Day 4 Write (stuck over 3 hours; `%` to wrap around, hint 2's wording): **deferred** to M18 parts 2 and 3: lesson changes (a `%` wrap-around exercise before the Write, a worked hint 2). The hint thresholds and "Watch a correct run" are not changed, as asked.
- Typing `System.out.println();`: **fixed** (e).
- Day 25 p3 typed grid with the keyboard open: **fixed** (d).
- Pace (Stage 1 lessons 20 to 30 minutes, Day 4 over 3 hours): **deferred** to parts 2 and 3 (lesson length is lesson content).
- Day 23 Write close to Watch 2: **deferred** to parts 2 and 3 (lesson change).
- Ideas: none listed, none proposed.
Deviations from the documents:
- ARCHITECTURE.md section 12, "Symbol row", still lists `Tab`, the symbol keys, the cursor keys, undo and redo; it does not mention the two snippet keys between `Tab` and the symbol keys. Not edited here (doc changes are part 3).
- (a) Grading, progress storage, the Room schema, the hint thresholds and "Watch a correct run" are unchanged. The warm-up's move to Watch is stored when Next is pressed, as before when the answer was right; because the warm-up result is stored at once, a lesson left before Next opens on Watch anyway.
- (b) N33 covers two object sides that are not `null`. `x == null` and an object against a primitive (which Java unboxes) keep the N03/N10 form.
- (c) The shorter working form without `<source> is` was added so that more lines can show the working within 100 characters; the request did not name it. Compound assignment (`sum += a * b`, N06) keeps its form ("adds 10").
- No library added.
Trace model changes (additive):
- `:trace` `Language.kt`: `EditorProfile.snippetKeys: List<SnippetKey> = emptyList()` and `data class SnippetKey(label, text, cursor)` (the cursor must lie within the text).
Known issues:
- **Signing key of the normal app.** This PC's `%USERPROFILE%\.android\debug.keystore` was created on 2026-12-08, so it is not the key that signed the installed apps. The check app would not update (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) and was uninstalled and installed again (allowed for the check app only). The normal `com.javavisual.app` (installed 2026-11-26) is signed with the old key: `.\gradlew.bat :app:installDebug` from this PC will fail the same way. **Do not uninstall it to get past this; that deletes the learner's progress.** Put the old `debug.keystore` back (from a backup or the PC that built M17) before installing the normal app. It was not touched in this session.
- NOT checked on the phone: the light theme; a wrong answer to a typed or grid Predict item and to a warm-up (covered by tests only); a warm-up left before Next (tested, not tried on the phone); the snippet keys in a Fix; font scales other than 1.0; a locked (not unlock-all) build.
- The checks above left drafts and progress in the check app (Day 25 Predict passed, Day 21 warm-up opened, Write drafts); it is the check app's own data.
- Unchanged: the M9 to M17 notes, lint warnings.
Next: M18 part 2 (lesson changes from FEEDBACK.md)

## M18 part 2: Stage 2 lessons against the quality bar (2026-12-08)
Result: done with notes (Stage 1 is not part of this part; see Deviations)
Built:
- `LESSON_FORMAT.md` section 12, two new items: **11 Practised before the Write** (every idea the Write needs is practised in an earlier phase of the same lesson, in Predict, Trace or Fix and not only in Watch, in a different problem; a gap is closed by adding practice, never by making the Write easier; Day 4's `% 26` is the example) and **12 Hint 2 works one example through** (real numbers, step by step to the answer, no code). Section 9's `hints` row and its example said hint 2 was "pseudocode"; both now point to item 12. The model lesson (section 13, Day 27) has the new hint 2.
- How item 7 ("the Write is new") was judged: a Write misses it when a program shown earlier in the same lesson (Watch, Predict, Trace or Fix) solves it once its fixed numbers are replaced by the Write's inputs. Checked by hand and by `Stage2QualityBarTest`, which compares each Write with every earlier program after blanking every number and input name. 11 lessons missed it: Days 13, 15, 16, 17, 18, 22, 23, 25, 26, 28, 29.
- Lessons changed (ids of lessons, segments and items unchanged; new items only added at the end of Predict):
  - Day 13 (`l01`): the Trace table was the Write (1 to 4 on one line). It now prints the squares on one line (`i * i + " "`), same rows and columns; `columnWhy` for `i` reworded. Hint 2.
  - Day 14 (`l02`): hint 2 only.
  - Day 15 (`l03`): the Fix was the Write (the table of n). It is now a table of squares, `i + " x " + i + " = " + i * i` for 1 to n, with the same bug (`i < n`), tests n = 4, 1, 7. Hint 2.
  - Day 16 (`l04`): the Fix was the Write (countdown to 0, Liftoff). It now counts down from an even n in steps of 2, then Go, with the same bug (`i > 0`), tests n = 6, 2, 0. Hint 2.
  - Day 17 (`l05`): Watch 2 and 3, the Trace and the Fix all count digits, which was the Write. New Write: print the digits of n from last to first on one line (407 gives 704, 120 gives 021, 0 gives 0); it still needs do-while for 0. New p4 (practice): add up the digits of 274 with `n % 10` in a do-while (13). Mutants `plain-while`, `divides-first` (two lines), `prints-n`, `stops-at-9`.
  - Day 18 (`l06`): Watch 1, the Trace and the Fix all find the smallest divisor, which was the Write. New Write: the largest number below n that divides n (12 gives 6, a prime gives 1). New p4 (practice): a loop counting down from 30 that breaks at the first multiple of 7 (28). Mutants `no-break`, `starts-at-n`, `counts-up`, `prints-in-loop`.
  - Day 19 (`l07`), Day 20 (`l08`), Day 21 (`l09`): hint 2 only.
  - Day 22 (`l10`): Watch 1 and 2 (2 to the power 5 in a long) were the Write (b to the power e). New Write: the product of the odd numbers from 1 to n, as a long (7 gives 105, 25 gives 7905853580625, past the int range). Practice was already there (product starts at 1: p1, p2, Fix; an int wraps: p3). Mutants `starts-at-0`, `int-result`, `every-number`, `stops-early`. 5 tests (was 6).
  - Day 23 (`l11`), the FEEDBACK.md item: Watch 1 and 2, Predict 1 and the Fix were the Write's doubling loop. The problem changed, not Watch 2: new Write: the smallest square number above n (10 gives 16, 9 gives 16, 1 gives 4). New p4 (practice): a loop that stops on a value worked out from the counter, `while (i * 3 < 20)` (7). Mutants `less-than`, `compares-i`, `prints-i`.
  - Day 24 (`l12`), Day 27 (`l15`): hint 2 only.
  - Day 25 (`l13`): Watch 1 and the Trace were the Write (rows of 1 to cols). New Write: rows lines of cols stars, each followed by a space and the line's number (`*** 1`). Practice: p1 (something printed once per row), p2 and the Fix (the line break after the inner loop). Mutants `number-first` and `number-in-inner-loop` (two lines each), `no-line-break`, `prints-cols`.
  - Day 26 (`l14`): Watch 1 was the Write (the multiplication table). New Write: an n by n board, `#` where i + j is even and `.` where it is odd. Practice: p3 (an if on both counters in a grid), Watch 2 and the Fix (i + j). Mutants `only-i`, `only-j`, `signs-swapped`, `product-not-sum`.
  - Day 28 (`l16`): Watch 1 and Predict 2 were the Write (the upside-down triangle of stars, which is also Stage 3's planned Day 36). New Write: line i counts down from n - i + 1 to 1 (`4 3 2 1 / 3 2 1 / 2 1 / 1`). New p4 (practice): an inner loop that counts down from i (`1 / 21 / 321`). Mutants `one-short`, `grows`, `counts-up`, `stops-at-2`.
  - Day 29 (`l17`): Watch 1 and Predict 2 were the Write (the right-aligned triangle, also Stage 3's planned Day 37). New Write: a diagonal, line i has i - 1 dots, a star, n - i dots. Practice: two inner loops in one row with formulas of i (p1, p2, p3, Trace, Fix). Mutants `before-uses-i`, `after-uses-i`, `before-uses-n`, `after-stops-early`.
  - Days 30 to 32 (`l18` to `l20`): hint 2 only.
  - Every changed Write is at least as hard as the one it replaces; no Write became easier. Every new prompt line is 50 characters or fewer.
- Hint 2 of all 20 Stage 2 lessons rewritten to item 12: one input worked through with real numbers to the answer (for example Day 23: "n is 10. 1 x 1 = 1, 2 x 2 = 4 and 3 x 3 = 9 are not above 10, so go on. 4 x 4 = 16 is above 10: stop and print 16."). Hint 1 changed only where the Write changed. Hint thresholds and "Watch a correct run" are unchanged.
- Checked against the rest of the bar, all 20 lessons, no change needed: item 1 to 6, 8 to 10 (one segment is the previous one with one change in each lesson; tables 3 to 12 rows with the first row given; Write tests include the smallest input, zero where it makes sense and a boundary; no "simply" or "obviously"; 2 to 4 segments, 2 to 4 predict items, 1 or 2 tables).
- Tests: new `Stage2QualityBarTest` (4): no Write of Stage 2 equals an earlier program of its lesson with numbers and input names blanked; hint 2 of every Stage 2 lesson has numbers and no code marks (`;`, braces, `System`, `==`, `<=`, `>=`, `++`, `--`, `+=`, `-=`, `&&`, `||`, `!=`); the example outputs of the eight new Writes and their key edges (Day 17: 0 and 021; Day 18 prime: 1; Day 22: 7905853580625; Day 23 square: 16); every mutant of the eight new Writes recognised with its own `why`. Updated: `Stage2Days13To18Test` (Day 13 table cells, p4 answers 13 and 28), `Stage2Days19To23Test` (p4 answer 7, Day 22 has 5 tests), `Stage2Days24To29Test` (Day 28 p4 answer).
Tests: `gradlew check :app:assembleDebug`: 627 passed (trace 36, interp-java 198, lesson 204, app 189), build successful. Validator V01 to V40 pass for the 32 lessons and the real JDK agrees with every program (V13).
On-device JDK check, Pixel 6, Android 17, `connectedDebugAndroidTest -PdeviceCheck=true` (screen kept on): 2 tests passed, **0 of 1216 differ** (1182 programs plus 34 rejected cases; expectations from Eclipse Adoptium 21.0.13.1). The old check app (signed with another key) was uninstalled first, as asked. Afterwards only `com.javavisual.app` was installed.
Checks on the Pixel 6 over adb, check app installed with `-PunlockAll=true`, no code changed during them:
- Day 23: Watch Part 1 stepped to its last step (17 of 17, "main is finished. The program ends.", output 64) and one step back (16 of 17). Write: the three prompt lines show as one line each with "Example: n = 10, It must print: 16"; the solution (`int i = 1; while (i * i <= n) { i++; } System.out.println(i * i);`) typed into the empty editor, one Run: "Lesson passed", "Next lesson: Day 24".
- Day 28: Watch Part 1 stepped to its last step (59 of 59, the shrinking triangle in Output) and one step back (58 of 59). Write: the four prompt lines show as one line each with the example `4 3 2 1 / 3 2 1 / 2 1 / 1`; the solution (counting down from `n - i + 1`) typed, one Run: "Lesson passed", "Next lesson: Day 29".
Feedback items (docs/FEEDBACK.md):
- Day 23 Write close to Watch 2: **fixed** (new Write and a practice item, above).
- Day 4 Write (practice of `%` for wrapping before the Write, a worked hint 2): **still deferred**, to part 3. Day 4 is a Stage 1 lesson and this part covers Days 13 to 32. The two rules it asked for are now items 11 and 12 of the quality bar, so Day 4 now misses the bar in a way a test can name.
- Pace (Stage 1 lessons 20 to 30 minutes, Day 4 over 3 hours): **still deferred** to part 3. Note: Days 17, 18, 23 and 28 now have a fourth predict item, about a minute each.
Deviations from the documents:
- `CURRICULUM.md` still specifies the old problems: the Fix of Days 15 and 16 and the Write of Days 17, 18, 22, 23, 25, 26, 28 and 29 (with their tests and mutants), and does not list the new p4 items. Not edited here (the user asked for the LESSON_FORMAT change only); CURRICULUM's own rule "The from-scratch problem is always a program the learner has not seen in the lesson" is what the change follows. Part 3 should bring CURRICULUM in line.
- Superseded notes of earlier entries: M14's "Day 17 Fix and Write are the same task", M15's "Day 23 quality bar item 7 only weakly met", M16's "Day 25 Fix is a dot grid (not the Write task)" (its Watch 1 was the Write).
- Stage 1 (Days 1 to 12) was not checked against the new items 11 and 12: every Stage 1 hint 2 is still pseudocode, and Day 4 misses item 11. `Stage2QualityBarTest` checks Stage 2 only.
- Judgement calls, not changed: Day 24's Write (a rectangle) is close to its Fix (a square) but needs the two limits the lesson is about, so it was kept; Day 21's Write (count the halvings) fits "two variables that change together" only loosely; Day 31's Write was already noted in M17 as only weakly new and passes the test above.
- Item 9 ("nothing longer than two lines on screen") is not met by hint 2, which is up to about 200 characters; hints were already several lines long as pseudocode, and the 240-character limit of section 9 allows it.
- No library added. No engine code, hint threshold, "Watch a correct run", Room schema or migration changed.
Trace model changes: none
Known issues:
- Progress: no lesson, segment or item id was renamed or removed, and nothing stored was touched, so no lesson's progress is reset. What a learner part-way through a changed lesson sees: a lesson still in Predict asks the new p4 too; a lesson past Predict stays where it is; a saved Write draft of a changed Write stays in the editor (code for the old problem); a passed lesson stays passed, and its Done page shows the passing code next to the new solution. The normal app was not installed, opened or changed in this session (its last update, 2026-12-08 11:48, is before this session's first device step).
- NOT checked on the phone: the new p4 items of Days 17, 18, 23 and 28; the new Fix of Days 15 and 16; Day 13's new table; the new Writes of Days 17, 18, 22, 25, 26 and 29 (JVM tests and the on-device interpreter run only); any hint 2 on screen (they open after 5 failed runs; their height was not measured); a wrong Write answer reaching a mutant `why` on the phone; the locked build; the light theme.
- The check app (`com.javavisual.app.check`, unlock-all build) is still installed with Days 23 and 28 passed in its own data.
- Unchanged: the M9 to M18 part 1 notes, including the signing-key note, and lint warnings.
Next: M18 part 3 (Stage 1 against quality bar items 11 and 12, Day 4 first; Pace; CURRICULUM.md and ARCHITECTURE.md symbol-row updates)

## M18 part 3: second look at Stage 2, Stage 1 changes, and the documents (2026-12-08)
Result: M18 complete (done with notes; see Deviations and Known issues)
Built, in the order of the request:
- (a) **A second look at part 2's eight new Writes.** For each, every idea its solution needs and the Predict, Trace or Fix item of the same lesson that practises it (item 11). "Plain use" means an idea an earlier lesson practised and the Write uses unchanged.

| Day | Write | Ideas the solution needs | Practised in this lesson by |
|---|---|---|---|
| 17 (replaced, see below) | add 1, 2, 3 ... to a total until it is n or more; print how many | a `do-while` runs once even when the check fails at the start (n = 0) | Watch 1, `p1`, `p2` (Predict), the Fix |
| | | `count++` before `total += count` (the order of two updates) | `p4` (new): `k++; total += k * 2` |
| | | the loop stops on a running total, not on the counter | `p4`: `while (total < 15)` |
| | | print the count after the loop | the Fix (prints `digits` after the loop) |
| 18 | the largest number below n that divides n | count down from `n - 1` | `p4` (a count down from 30 with `break`); Day 16 |
| | | `n % i == 0` | Trace, Fix |
| | | `break` at the first match | `p1`, `p2`, `p3`, Fix |
| | | going down, the first match is the largest | `p4` (28 for the multiples of 7) |
| 22 | the product of the odd numbers 1 to n, as a `long` | a product starts at 1 | `p1`, `p2`, Trace, Fix |
| | | multiply by the counter, loop to n inclusive | `p2`, Fix |
| | | `long`, and an `int` wraps | `p3` |
| | | step by more than one (`i += 2` from 1 gives the odd numbers) | `p4` (new): `i += 4` from 1 to 9 |
| 23 | the smallest square above n | a loop until a value passes a test | `p1`, `p2`, `p3`, Trace, Fix |
| | | `<=` against `<` (above n, not at least n) | `p2`, Fix |
| | | the test is a formula of the counter (`i * i <= n`) | `p4` (`i * 3 < 20`, added in part 2) |
| 25 | `rows` lines of `cols` stars, then a space and the line's number | the stars in the inner loop, the line break after it | Trace, Fix, `p2` |
| | | the row counter printed once per row | `p1` (a dash once per row), `p3` (`"Row " + i`) |
| 26 | an n by n board, `#` where i + j is even | a cell from both counters; an `if` on both counters | `p1`, Trace, `p3` (`i == j`) |
| | | the parity of a sum, with the brackets: `(i + j) % 2 == 0` | **missing; `p4` added**: count the cells where `(i + j) % 2 == 0` in a 4 by 4 grid (8) |
| 28 (replaced, see below) | line i shows `i * j` for j from i to n | an inner loop that starts at `i` and stops at `n` | **new `p4`**: `for (int j = i; j <= 3; j++)` printing j |
| | | the inner part gets shorter as i grows (a table of row against count) | Watch 1, `p1`, `p2`, Fix |
| | | a cell from both counters | plain use of Day 26 (Watch 1, `p1`, Trace) |
| 29 | line i: `i - 1` dots, a star, `n - i` dots | two inner loops in one row; `n - i` as a limit | Watch 1, `p1`, `p2`, Trace, Fix |
| | | `i - 1` as a limit; one `print` between the two loops | **missing; `p4` added**: dashes up to `i - 1`, then one star (`*` / `-*` / `--*` / `---*`) |

- **Writes that took a problem CURRICULUM plans for a later stage: Days 17 and 28, replaced.** Day 17's digits backwards is Stage 4's (Day 51 "the last digit, and the rest", Days 52 and 53). New Day 17 Write: how many numbers 1, 2, 3 ... must be added to reach a total of n (12 gives 5, 10 gives 4, 0 gives 1: the 1 is always added; a plain `while` fails only for 0). Its `p4` was the digit sum (also Stage 4's Day 52): it is now a `do-while` that adds `k * 2` until 15 (k is 4). Day 28's number triangle that counts down (`4 3 2 1 / 3 2 1 / 2 1 / 1`) is Stage 3's Day 36 (n - i + 1 per row) with numbers, and Day 45's number triangles: new Write: line i shows `i * j` for j from i to n (4 gives `1 2 3 4 / 4 6 8 / 9 12 / 16`). Its `p4` (an inner loop that counts down from `i`) is now an inner loop that starts at `i`. Mutants of the new Writes: Day 17 `plain-while`, `one-too-many`, `adds-before-counting`, `prints-total`; Day 28 `starts-at-1`, `stops-at-i`, `sum-not-product`, `one-short`. Both new Writes are at least as hard as the ones they replace (each needs a new idea with its own practice item) and are not in CURRICULUM's Stage 3 or 4 lists. Not replaced, with the reason: Day 18 (largest divisor below n; Stage 4's Day 56 and 57 are "trying every divisor" and "stop at the first divisor", other problems), Day 22 (odd product against Day 59's factorial), Day 23, Day 25, Day 26, Day 29 (none is a Stage 3 or 4 problem in CURRICULUM). The overlaps that remain are listed at the end of Stage 2 in CURRICULUM.md for P3 and P4 (for example Day 28 Watch 1 is Day 36's problem).
- Practice added (new items only at the end of Predict, no id changed): Day 22 `p4`, Day 26 `p4`, Day 29 `p4`; Day 17 `p4` and Day 28 `p4` replaced (see above). Day 17's example test is n = 12 (answer 5), not n = 10, so it differs from Day 23 `p3` (`while (sum < 10)`, "4 10") and does not repeat it.
- (b) `CURRICULUM.md` brought in line with part 2 and part 3: Stage 2 entries for Days 13 (the Trace prints squares), 15 and 16 (the Fix is no longer the Write), 17, 18, 22, 23, 25, 26, 28 and 29 (new Writes with tests and mutants, the Fix of Day 26, new `p4` items), a line that every hint 2 works an example through, and the Stage 1 entries of Days 3, 4, 11 and 12. New rules for every lesson (practised before the Write, worked hint 2, 50-character prompt lines, no repeated Write). A new table at the end of Stage 2 lists every Write of Days 1 to 32 and what Stages 3 and 4 must plan around (Day 24's rectangle against Day 34, Day 27's triangle against Day 45, Day 28 Watch 1 and Day 29 Watch 1 against Days 36 and 37, Day 17's digit counting against Day 52, the divisor and product Writes against Days 56, 57 and 59). Entries that differed from the lessons for other reasons (for example Day 18 Watch with 91 instead of 21) were left as they were.
- (c) `QualityBarTest` (renamed from `Stage2QualityBarTest`): the new-Write test (item 7) and the hint 2 test (item 12) cover every lesson after Stage 1 in `course.json` (today Days 13 to 32; Stage 3 and later as soon as their lessons are listed), and hint 2 also covers Day 4. The test that Stage 2 has 20 lessons stays. New: no Write repeats another lesson's Write (all 32 lessons, solutions compared with every number and input name blanked); no Write prompt line of any stage is longer than 50 characters (replaces the Stage 2 only test of `Stage2Days30To32Test`).
- (d) ARCHITECTURE.md section 12, "Symbol row": now lists the snippet keys between `Tab` and the symbol keys, with a bullet for the `println` and `print` keys (what they insert, the cursor between the brackets, one undo step each, the content description, the `snippetKeys` field of the profile).
- (e) Day 4 (FEEDBACK.md): the Write, its tests and "Watch a correct run" are unchanged. New Watch part 4, a clock (`10 + 5` is 15, `15 % 12` is 3, `4 % 12` stays 4), and new Predict `p4`, days of a week numbered 0 to 6 (`(5 + 4) % 7` and `(5 + 1) % 7`: 2 and 6; wrong answers explain going round and that a number below 7 is left alone, each with a replay). Hint 2: "c is y, which is place 24 (a is place 0). k is 3. 24 + 3 = 27. The last place is 25, so go round: 27 % 26 = 1. Place 1 is b, so print b." The lesson's goal and third takeaway now name the wrap-around; its `minutes` is 25 (was 20).
- (f) Day 11 Watch part 2: four notes. An Integer variable points to an object that holds the number; `==` asks if both variables point to one object, and Java reuses one for each value from -128 to 127; 128 is above 127, so each 128 makes a new object and p and q point to two objects; `equals` compares the values inside, so wrapper values are compared with `equals`. **No note sends the learner to the Variables tab**: it shows `Integer x = → 127` and `Integer y = → 127` (an arrow and the object's text), which does not tell which object either points to. The heap graph (M39) will.
- (g) Day 12 Watch part 2: the note at line 10 gives the order (brackets first, then `*` and `/` before `+` and `-`, left to right within a level); the old note about the tiers moved to the last step (line 12, the print). The first Stage 1 lesson that mixes `*` or `/` with `+` or `-` is **Day 3** (Watch 2 `(a + b) / 2`, Predict `p2` `1 / 4 + 0.5`; Day 2 has only `+` in text). It taught left to right only ("Java works from left to right"), which is wrong for `1 / 4 + 0.5`. Day 3 Watch 2's first note now says brackets first; Watch 3 has a third line, `2 + 6 / 2` (5, with a note that `/` runs before `+` although `+` is written first); takeaway 3 now reads "Brackets first, then * and / before + and -. Within one level, Java goes from left to right."
- (h) `QualityBarTest.noWritePromptLineRunsToASecondLineOnThePhone` covers every stage. The 13 Stage 1 lines over 50 characters (Days 3, 4, 6 x2, 7 x2, 8 x2, 9, 10, 11, 12 x2) were shortened or split over the 4 lines a prompt may have; each now keeps its meaning (Day 12 says "the rest cost 10 each" for the units above 200). No test, hint or mutant changed with them.
- (i) `MILESTONES.md`: "P milestones: the rules" gained the quality bar (items 11 and 12, with the ideas and practice listed per lesson and hint 2's example), no repeated Write and no Write of a later stage's problem, mutants run against every test while planning (compile, fail a test, differ from every other mutant, at most two edits), trace columns that are variables seen at every row, Watch segments within 200 steps, unused warm-up sources, a 20-minute target, and 50-character prompt lines. The content-milestone rules say that fixing an on-device JDK mismatch under the standing rule is the one engine change allowed. No engine code was changed in this part, and no lesson id, segment id or item id was removed or renamed.
Feedback items (docs/FEEDBACK.md, now under "Handled in M18"; the answers to the four questions stay for P3):
- Right answers with no sign (Predict, warm-up): **fixed** (part 1). Day 11 Watch part 2: **fixed** (parts 1 and 3). Day 12 line 10: **fixed** (parts 1 and 3). Day 4 Write (`%` to wrap, hint 2): **fixed** (part 3). `println` and `print` keys: **fixed** (part 1). Day 25 p3 grid: **fixed** (part 1). Day 23 Write: **fixed** (part 2). Day 4 over 3 hours: **addressed, not re-measured** (part 3: the practice the Write needed is now in the lesson, and `minutes` is 25; the time a learner takes was not measured again).
- Most Stage 1 lessons 20 to 30 minutes (20 would be ideal): **deferred to P3** (inside the quality bar's band; no lesson cut; P rules now ask for about 20 minutes). Lessons changed in M18 got one Predict item longer (Day 4 also one Watch segment).
- Visuals, Bugs: nothing to do. Ideas: none, no proposals.
Tests: `gradlew check :app:assembleDebug --rerun-tasks`: 628 passed (trace 36, interp-java 198, lesson 205, app 189), build successful. Validator V01 to V40 and the JDK differential (V13) pass for all 32 lessons.
On-device JDK check, Pixel 6, Android 17, `connectedDebugAndroidTest -PdeviceCheck=true` (screen kept on, restored afterwards): 2 tests passed, **0 of 1221 differ** (1187 programs plus 34 rejected cases). The check app was then installed with `-PunlockAll=true` for the checks below. The normal app was not touched. No engine code changed.
Checks on the Pixel 6 over adb, check app only, no code changed during them:
- Day 4: Watch part 4 steps 4 to 6 (notes shown), Predict questions 1 to 4 (question 4: a wrong answer gave its explanation and a replay with the working "(day + 4) % 7 is (5 + 4) % 7 = 9 % 7 = 2"), Write: three prompt lines of one line each; after 5 failed runs hint 2 reads "c is y, which is place 24 ...".
- Write prompts (the "(h)" lines), one line each on screen (node height of one line) for Days 3, 6, 7, 8, 9 and 10.
Deviations from the documents:
- Day 17 and Day 28's part 2 Writes replaced (see (a)). Day 17's new Write overlaps in idea with Day 23's "stop on a value" (practised by Day 17 `p4`); judged acceptable.
- Not requested and not done: other Stage 1 hint 2s are still pseudocode and Stage 1 lessons were not checked against items 11 and 12 (only Day 4).
Known issues:
- NOT checked on the phone by the session: Day 11 Watch part 2 notes and its Variables tab; Day 12 Watch part 2 notes (lines 10 and 12) and the Write prompts of Days 11 and 12 (the check script did not reach them: the Write tab was not found after Day 10); Day 3 Watch 3 new line and takeaway; Day 17 new Write and `p4`; Day 22, 26 and 29 `p4`; Day 28 new Write and `p4`; the locked build; the light theme. The check app (unlock-all) is installed with Day 3 to 4 progress in its own data. The signing-key note of M18 part 1 still applies (normal app).
- Checked by the user, in the normal app: Days 3, 4, 11 and 12 are fine. This covers the Day 3 Watch 3 line and takeaway, Day 4's new Watch part and Predict item, Day 11 Watch part 2 and Day 12 Watch part 2, and the Write prompts of Days 11 and 12.
- The user will check the Stage 2 changes (Days 13 to 32, including the new Days 17, 22, 26, 28 and 29 items listed above) as they reach those lessons.
Trace model changes: none
Next: P3 (Stage 3 specification).

## P3: Stage 3 specification (2026-12-10)
Result: done with notes
Built:
- `docs/curriculum/stage-03.md`: full specification of Days 33 to 50 (`java-s03-l01` to `java-s03-l18`). Each entry has the concept, length, row table, warm-up, every Watch segment (code, visualizers, notes with their steps, output), every Predict item (code, input, answer, wrong answers with why and replay, what it practises), the trace table (code, rows, columns, the filled table, column whys), the Fix (story, code, the fixed lines, tests with expected and buggy outputs, bugWhy), and the Write (mode, prompt lines, tests with outputs, reference solution, mutants with their edits, the tests each fails and why, hints 1 and 2, and the table of ideas the Write needs against the item that practises each). Also: line-number convention (code lines from 1; add 2 in a `body` lesson file, prompts included), notation, the warm-up table, the Stage 3 Writes, and where the Writes differ from the day list.
- What Checkpoint A and M18 taught, applied: about 20 minutes (Days 33 to 35, 37 to 40, 46, 48), 25 (Days 36, 41 to 45, 47, 49) or 30 (Day 50); at most 3 Watch segments and 3 Predict items; every idea a Write needs is practised in a Predict item, the trace table or the Fix of the same lesson, in another problem; hint 2 works the example test through with real numbers and no code; a gentle ramp (one inner loop, then spaces and stars, then two outer loops, then one test per place, then numbers and letters); every pattern Predict item uses `grid` input; one `text` item per lesson marked `warmupOk`.
- `CURRICULUM.md`: the Stage 3 Writes added to the table of Writes used (end of Stage 2), and a pointer from the Stage 3 day list to the new file.
Tests (documents only; no code, lesson file or phone changed): a scratch script (outside the repository) ran all 655 programs of the spec (Watch, Predict, Trace, Fix code and fixed code with each test, reference solution and every mutant with each test) on the interpreter at `103ed80` and with OpenJDK 21.0.13: **0 of 655 differ** in output or in how the run ended. Every expected output in the spec is the JDK's. The same script checked every LESSON_FORMAT and P rule it could: counts and lengths, note and replay steps exist, at most 200 steps per Watch, Predict and Trace program (largest 170), trace rows (3 to 12) and columns (variables seen at every row), Fix code and fixed code differ in 1 or 2 lines and the code fails a test, mutants (at most two edits, `find` once on its line, compile, fail a test, no step limit, outputs differ from every other mutant), item 7 (no Write is a program of its own lesson, a Stage 1 or 2 Write from the lesson files, or another Stage 3 Write, with numbers and inputs blanked), hint 2 (numbers, no code marks), 50-character prompt lines, grid input for pattern answers, unused warm-up items. All pass. `gradlew check` was not run: nothing it builds changed.
Deviations from the documents:
- Several Writes are a variation on the day's shape rather than the shape itself, because the shape is a Stage 2 Write or Watch (CURRICULUM's note at the end of Stage 2) or the lesson's own Watch 1: Day 34 (`#` rectangle over a dot rectangle), Days 35 to 40 (the shape with other contents), Day 41 (an arrow, not a diamond), Day 44 (a hollow upside-down pyramid), Day 45 (rows with their sums), Day 46 (Floyd's numbering upside down), Day 47 (`32123`, not `12321`), Day 48 (`CBA`, not `ABC`). Titles and ideas of the day list are kept. Listed in `stage-03.md`.
- "Every lesson starts from a row table" (CURRICULUM) has no element of its own in `LESSON_FORMAT.md`. The spec gives each lesson's row table and puts it in Watch 1's title and first note (and in its iteration table where Watch 1 has one: Days 33, 35 to 40, 49, 50). Days 34, 41 to 48 show it through notes only.
- No `choice` Predict items in Stage 3 (every multi-line answer is `grid`, every single answer `text`).
Trace model changes: none
Interpreter features needed beyond INTERPRETER_SPEC section 6: none (J2 loops, J1a `if`, `||`, `boolean`, `char` arithmetic and the `(char)` cast on Day 48).
Known issues:
- Open questions for the user (listed in the report): FEEDBACK question 4 (are 20 loop lessons right?) is still unanswered and P3 asks it again; the Writes of Days 41 (18 lines) and 50 (29 lines, `file`) are long to type on a phone; Day 49's prompt gives the Pascal formula, because finding it is not a Stage 3 idea; several Writes join two practised parts (item 7 judged by the blanked-program test and by hand).
- The scratch script that made the checks is not in the repository; M19 to M21 repeat the checks with the validator, `QualityBarTest` and the on-device check when they write the lesson files.
Next: M19 (Stage 3, Days 33 to 38).
