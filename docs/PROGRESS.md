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
- Acceptance checks 1 to 4 (Lab) are PENDING: no device was attached during the session.
- A `break` inside a loop without braces that sits inside a `switch` is not named as a loop `break` (the loop itself is). Irrelevant once M3 takes the J2 names off the list.
- Lint warnings unchanged (portrait lock, `allowBackup`, no launcher icon).
Next: M2
