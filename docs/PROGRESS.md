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
- Emulator launch check skipped by request (no emulator available). Acceptance items 1 to 3 are PENDING: app installs and opens on `Medium_Phone`; Learn and Lab tabs switch; light/dark theme changes colors; `adb shell dumpsys package com.javavisual.app | findstr permission` shows no `INTERNET`.
- Lint warnings (not failures): portrait lock, `allowBackup`, no launcher icon.
Next: M1
