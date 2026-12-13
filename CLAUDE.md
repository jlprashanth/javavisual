# JavaVisual

An offline Android app that teaches Java by showing code run step by step. A Java-subset interpreter written in Kotlin produces a full execution trace; every visualization, answer and piece of feedback is computed from that trace. One learner, one phone, no account. Stack: Kotlin, Jetpack Compose (Material 3), Room, MVVM. Modules: `:trace`, `:interp-java`, `:lesson`, `:app`.

## Your job in a session

**Build exactly one milestone from `docs/MILESTONES.md`, then stop and report.**

1. Read `docs/PROGRESS.md` to find the next milestone, then that milestone's entry and only the document sections it names.
2. Build it. Do not start or prepare the next milestone.
3. Run `.\gradlew.bat check :app:assembleDebug`. Fix until it passes. From M15 on, also run the on-device check (Commands, below) and put its result in `PROGRESS.md` and the report. Mismatches are fixed under the on-device check rule (below) and logged there, never hidden.
4. Append your entry to `docs/PROGRESS.md` in the format given in `MILESTONES.md`.
5. Report: what you built, test results, any deviation from the documents, and the acceptance checks the user should now run on the Pixel 6.

The documents make the decisions. Do not redesign. If a document is wrong, incomplete, or contradicts another, say so in the report and in `PROGRESS.md`; do not quietly pick your own way.

## Non-negotiables

1. **Visual first.** Every concept is steppable execution before any explanation. Stepping backward must work.
2. **Five phases per lesson:** watch, predict, trace table, fix a bug, write from scratch (plus a warm-up question).
3. **Hard gating.** A lesson is passed only when the from-scratch code passes every test. No skip control in any build. Unlimited retries. No streaks, lives, timers, points or confetti.
4. **Wrong answers explain the misconception** and replay the exact step where the thinking went wrong.
5. **Fully offline.** No `INTERNET` permission, no login, no analytics. No bundled JVM, no remote compiler.
6. **Lesson content lives in JSON assets.** No lesson text or answer in Kotlin. On-screen text is short and plain.
7. **The learner's progress is safe.** The normal build (`com.javavisual.app`, name "JavaVisual") holds the learner's real progress. Never uninstall it, never clear its data, never open or play lessons in it, and never install over it for a check. Every device check, locked or with `-PunlockAll=true`, uses only the separate app `com.javavisual.app.check` ("JavaVisual Check"), which has its own data and may be cleared or uninstalled freely. Progress must survive every update: a change to the Room schema needs a real migration and a test of it; `fallbackToDestructiveMigration` is never used. Connected (instrumented) tests install, run and remove the check app only: Gradle refuses `connected*` and `install*AndroidTest` tasks without `-PdeviceCheck=true` (or `-PunlockAll=true`), and the test itself fails unless it runs in `com.javavisual.app.check`.

## Hard rules for code

- The trace model in `:trace` is frozen after M1. Additive changes only, each logged in `PROGRESS.md`.
- Visualizers are pure functions of `(trace, stepIndex, spec)` and import only `:trace`.
- `:trace`, `:interp-java`, `:lesson` are pure Kotlin/JVM. Only `app/.../lang/Languages.kt` may import `com.javavisual.interp.java`.
- Unsupported Java is reported as "Not supported yet: <feature>", never as the learner's mistake.
- Interpreter tests are data-driven from `docs/catalog/*.md`. Never retype catalog programs into Kotlin and never edit a recorded `stdout`: it came from the real JDK.
- Lesson files must pass `LessonValidator`; a failing lesson fails the build.
- Do not add libraries beyond those in `docs/ARCHITECTURE.md` section 2 without reporting it.
- Commit only when the user asks (cloud sessions: see "Cloud sessions", below, which says when to commit and push).

## Commands (Windows PowerShell, repository root; JDK 21 on PATH; SDK at `%LOCALAPPDATA%\Android\Sdk`)

```
.\gradlew.bat :trace:test :interp-java:test :lesson:test   # fast tests, no device
.\gradlew.bat check :app:assembleDebug                     # the gate for every milestone
.\gradlew.bat :app:installDebug -PdeviceCheck=true         # "JavaVisual Check" (com.javavisual.app.check), lessons locked as for a learner: the build for device checks
.\gradlew.bat :app:installDebug -PunlockAll=true           # the same separate app, all lessons open (implies deviceCheck)
.\gradlew.bat :app:installDebug                            # the NORMAL app, the learner's own: only the user runs this, never a session
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices   # confirm the Pixel 6 is connected
adb shell svc power stayon usb                             # BEFORE a session's FIRST device step (install, test, check over adb): the screen must not lock
.\gradlew.bat :app:connectedDebugAndroidTest -PdeviceCheck=true   # the on-device check (below): installs, runs and removes the CHECK app only
adb shell svc power stayon false                           # AFTER the session's LAST device step: back to normal
.\gradlew.bat :lesson:generateDeviceCheckData              # only the desktop half of the on-device check: writes lesson\build\devicecheck\devicecheck.json
```
Test device: my Pixel 6 over USB. The emulator is not used. (`adb` above is `$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe`.)

**Screen lock.** Run `adb shell svc power stayon usb` before the session's first device step of any kind (an install, the on-device check, a check over adb), not only around the on-device check, so the screen never locks in between; run `adb shell svc power stayon false` after the session's last device step. (The phone locked during M17's sweep, which came after the on-device check.)

**The on-device check** (`InterpreterOnDeviceTest`, `app/src/androidTest`) runs every catalog program of the implemented levels and every program of every lesson file (Watch, Predict, Trace, Fix code and fixed code, Write solution and each mutant, each with each test) through the interpreter on the phone (ART) and compares output, how the run ended, and exception messages with the real JDK's, generated on the desktop and packaged in the test APK. It is never skipped. **A mismatch is fixed, not just listed:** fix the interpreter so the phone matches the JDK, add a test for it, and log it in `PROGRESS.md`. Never edit the JDK data, skip a program, or add an exception to make the check pass. If a fix would be bigger than the milestone, stop and report it instead.

## Cloud sessions

Applies when the session runs in a Claude Code cloud container (Linux, `bash`, no `adb`) and not on the user's PC. In a cloud session there is no phone: it overrides the Windows commands and the device steps above.

- **Setup.** The environment runs `scripts/cloud-setup.sh` (installs `platforms/android-37.0`, `build-tools/36.0.0`, `platform-tools`, `cmdline-tools` into `/opt/android-sdk`) and sets `ANDROID_HOME=/opt/android-sdk`. Use `./gradlew` instead of `.\gradlew.bat`. If `ANDROID_HOME` is unset or the SDK is missing, run `bash scripts/cloud-setup.sh` once and export `ANDROID_HOME`. If `compileSdk` or the AGP version changes, update that script in the same change.
- **Maven Central answers 429 (too many connections).** Stop the Gradle daemons (`./gradlew --stop`) and run the gate with `--max-workers=2`: `./gradlew check :app:assembleDebug --max-workers=2`. It is not a code problem.
- **No phone: skip every device step.** Do not run `adb`, `installDebug`, `connected*`, `svc power stayon` or any other device step, and do not ask the user to run them in the session. Build the gate only: `./gradlew check :app:assembleDebug`. The desktop half of the on-device check (`:lesson:generateDeviceCheckData`) may run; its device half cannot.
- **Device checks pending.** Every skipped device step, and every acceptance check the user must still run on the Pixel 6, goes under the `## Device checks pending` heading in `docs/PROGRESS.md` (one line each: milestone, what to check, how). Add to it; remove a line only when the user confirms the check was done. Also list them in the report. A skipped on-device check is never reported as passed.
- **Throwaway signing key.** APKs built in the cloud are signed with a throwaway debug key generated in the container. They must never be installed on the user's phone, in either the normal app or the check app: say so in the report, and never offer, attach or link the APK as something to install. Phone installs are built on the user's PC only.
- **Never commit a keystore.** No `*.jks`, `*.keystore` or `*.p12`, no signing config with passwords, no key material of any kind.
- **Commit and push straight to `main`.** When `./gradlew check :app:assembleDebug` passes, commit the milestone (code, `PROGRESS.md` entry, docs) and run `git push origin HEAD:main`. Do not create a branch or a pull request. If the gate fails, do not commit or push; report it. If the push is rejected, `git fetch origin main`, rebase onto it, re-run the gate if anything changed, and push again; never force-push.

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
