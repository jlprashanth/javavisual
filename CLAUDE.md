# JavaVisual

An offline Android app that teaches Java by showing code run step by step. A Java-subset interpreter written in Kotlin produces a full execution trace; every visualization, answer and piece of feedback is computed from that trace. One learner, one phone, no account. Stack: Kotlin, Jetpack Compose (Material 3), Room, MVVM. Modules: `:trace`, `:interp-java`, `:lesson`, `:app`.

## Your job in a session

**Build exactly one milestone from `docs/MILESTONES.md`, then stop and report.**

1. Read `docs/PROGRESS.md` to find the next milestone, then that milestone's entry and only the document sections it names.
2. Build it. Do not start or prepare the next milestone.
3. Run `.\gradlew.bat check :app:assembleDebug`. Fix until it passes.
4. Append your entry to `docs/PROGRESS.md` in the format given in `MILESTONES.md`.
5. Report: what you built, test results, any deviation from the documents, and the acceptance checks the user should now run on the emulator.

The documents make the decisions. Do not redesign. If a document is wrong, incomplete, or contradicts another, say so in the report and in `PROGRESS.md`; do not quietly pick your own way.

## Non-negotiables

1. **Visual first.** Every concept is steppable execution before any explanation. Stepping backward must work.
2. **Five phases per lesson:** watch, predict, trace table, fix a bug, write from scratch (plus a warm-up question).
3. **Hard gating.** A lesson is passed only when the from-scratch code passes every test. No skip control in any build. Unlimited retries. No streaks, lives, timers, points or confetti.
4. **Wrong answers explain the misconception** and replay the exact step where the thinking went wrong.
5. **Fully offline.** No `INTERNET` permission, no login, no analytics. No bundled JVM, no remote compiler.
6. **Lesson content lives in JSON assets.** No lesson text or answer in Kotlin. On-screen text is short and plain.

## Hard rules for code

- The trace model in `:trace` is frozen after M1. Additive changes only, each logged in `PROGRESS.md`.
- Visualizers are pure functions of `(trace, stepIndex, spec)` and import only `:trace`.
- `:trace`, `:interp-java`, `:lesson` are pure Kotlin/JVM. Only `app/.../lang/Languages.kt` may import `com.javavisual.interp.java`.
- Unsupported Java is reported as "Not supported yet: <feature>", never as the learner's mistake.
- Interpreter tests are data-driven from `docs/catalog/*.md`. Never retype catalog programs into Kotlin and never edit a recorded `stdout`: it came from the real JDK.
- Lesson files must pass `LessonValidator`; a failing lesson fails the build.
- Do not add libraries beyond those in `docs/ARCHITECTURE.md` section 2 without reporting it.
- Commit only when the user asks.

## Commands (Windows PowerShell, repository root; JDK 21 on PATH; SDK at `%LOCALAPPDATA%\Android\Sdk`)

```
.\gradlew.bat :trace:test :interp-java:test :lesson:test   # fast tests, no emulator
.\gradlew.bat check :app:assembleDebug                     # the gate for every milestone
.\gradlew.bat :app:installDebug                            # needs the Pixel 6 connected over USB
.\gradlew.bat :app:installDebug -PunlockAll=true           # verification build: all lessons open
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices   # confirm the Pixel 6 is connected
```
Test device: my Pixel 6 over USB. The emulator is not used

## Documents

| File | Use it for |
|---|---|
| `docs/MILESTONES.md` | What to build now, files, acceptance checks, session protocol |
| `docs/PROGRESS.md` | What has been built, deviations, known issues |
| `docs/ARCHITECTURE.md` | Modules, packages, data flow, Room schema, navigation, editor, TypeScript plug-in |
| `docs/INTERPRETER_SPEC.md` | Trace model, runtime interface, step rules, Java subset per level, diagnostics |
| `docs/catalog/*.md` | Interpreter test cases (172), machine-read by `CatalogTest` |
| `docs/VISUALIZERS.md` | Player and each visualizer: what is shown, which trace fields drive it |
| `docs/LESSON_FORMAT.md` | Lesson JSON schema, validator rules, the model lesson |
| `docs/CURRICULUM.md` | The 148 lessons; full specifications for Stages 1 and 2 |
