# Fitnez2

Android workout tracker (Kotlin, Jetpack Compose + Material 3, Room, Coroutines/Flow,
sealed localization in `core.localization`).

## Build, Test & Deploy

- Fast compile check: `./gradlew compileDebugKotlin --daemon`
- Targeted test(s): `./gradlew testDebugUnitTest --tests "<Package>.<Class>[.<method>]" --daemon`
- Static analysis (zero-baseline, `config/detekt.yml`): `make detekt`
- Full quality gate (`detekt` + `lintDebug` + `testDebugUnitTest` + `koverVerifyDebug` + `koverLogDebug`): `make test`
- Coverage HTML report (when inspecting gaps): `make coverage-report`
- Install to emulator/device: `make dev-install` (debug) / `make install` (release)
- Check `Makefile` for canonical commands before inventing your own.

## Verification Protocol (Confirm Everything, No Ceremony)

Never assume code compiles, passes tests, or looks right — **always confirm your change works before finishing**, using the right check for the change instead of wasting cycles on mindless RED-first boilerplate:

1. **Bugs, regressions, races & data issues**:
   - **Confirm the real root cause first** by tracing the full flow and reproducing the failure (a targeted failing test or deterministic repro) before editing production code.
   - Grep every caller and fix the shared root cause once — not just the reported symptom.
   - Leave a **permanent regression test** proving the bug stays fixed.
2. **Non-trivial logic & interactions** (services, DAOs/migrations, Paging, date/math logic, verifiers, state holders, gestures):
   - Add focused unit or Robolectric Compose tests placed next to the feature (`app/src/test/java/com/nnoidea/fitnez2/<package>/`, not dumped into a monolith).
   - Cover real behavior and edge cases (empty/boundary inputs, reactive Flow transitions, async Room/DataStore ordering — use `waitUntil` for async IO rather than assuming `waitForIdle()` waits for Room/DataStore).
3. **Visual, styling & simple UI changes** (fonts, spacing, colors, copy, icons, animations, simple wiring):
   - No forced RED-first test ceremony for trivial tweaks, **but still verify them**: render a `@Preview` via `android preview render`, inspect on a running emulator with the `android` CLI / `make dev-install`, or run a focused Robolectric check.
4. **Fast iteration → one full gate**:
   - Iterate with fast targeted compiles/tests (`--daemon`), then run **`make test`** once at the end.
   - Keep `koverVerifyDebug` (`>= 80%` floor) green. Delete dead code instead of writing tests for unused lines.

### Autonomous Android Inspection

The `android` CLI (`android` / `~/.local/bin/android`) is installed. Use it to render Compose `@Preview`s, inspect UI layouts/screenshots on an emulator, or check official Android docs whenever visual or runtime verification is needed. For device crash triage, dump errors directly instead of scrolling logcat: `adb logcat -d -s AndroidRuntime:E,FATAL:E`.

## Architecture & Conventions (Mandatory)

Read [ARCHITECTURE.md](ARCHITECTURE.md) before modifying screens, services, persistence, navigation, haptics, or feedback. Mechanically enforced by [ArchitectureGuardTest.kt](app/src/test/java/com/nnoidea/fitnez2/ArchitectureGuardTest.kt):

1. **Strict one-way layers**: `ui` → `service` → `data` / `verification` → `core`. Never import `ui/` or Compose into `data/`, `service/`, `verification/`, or `core/` (except `AppStrings.kt`); never import `AppDatabase`, `dao`, `SettingsRepository`, or `MainActivity` into `ui/`.
2. **Canonical screen pattern**: Thin `<Feature>Screen.kt` + `@Stable <Feature>State.kt` (`remember<Feature>State`) + optional pure `<Feature>Logic.kt`. Provide `@Preview` for reusable UI components.
3. **One way only**:
   - **Navigation**: `AppPage` route builders & callbacks in `FitnezApp` (never `Intent(..., MainActivity::class.java)` in `ui/`).
   - **User feedback**: `LocalGlobalUiState.current.showSnackbar(...)` or inline M3 `supportingText` (never `Toast.makeText`).
   - **Haptics**: Explicit feedback via `HapticEngine` (`LocalHapticFeedback`); don't duplicate built-in feedback on standard controls; never use raw View or Vibrator APIs.
   - **Database**: Room `exportSchema = true` with explicit tested `Migration`s (never `fallbackToDestructiveMigration`). Timeline and filtered history use Room `PagingSource`s through `RecordService`; `UiSignal` carries scroll/reset requests only.
   - **Localization**: Zero hardcoded user-facing strings — use `globalLocalization` (`EnStrings.kt` + per-language overrides in `core.localization`, including parameterized `open fun` strings). Developer-only showcase labels can live in `EnStrings.kt`.
   - **No unsafe production primitives**: Never use `GlobalScope`, `Thread.sleep`, `runBlocking`, `print`/`println`, or `!!` in `app/src/main/java/`.
4. **Keep docs & guards in sync**: Never silence a guard test, add `@Ignore`, or re-introduce `detekt-baseline.xml`. Update `ARCHITECTURE.md`, `AGENTS.md`, and `ArchitectureGuardTest.kt` together if an architectural rule intentionally changes.

## Engineering Discipline (Ponytail)

Lazy means efficient, not careless. The best code is the code never written. After understanding the problem end-to-end, stop at the first rung that holds:

1. Does this need to be built at all? (YAGNI)
2. Does it already exist in this codebase? Reuse it.
3. Does the stdlib, Android platform, or an installed dependency already do it? Use it.
4. Can it be one line? Make it one line.
5. Only then: write the minimum clean code that works.

- No unrequested abstractions, boilerplate, or new dependencies. Deletion over addition; boring over clever; fewest files possible.
- Pick the edge-case-correct option when two simple approaches are the same size.
- Mark deliberate simplifications that carry a known ceiling with a `ponytail:` comment naming the ceiling and upgrade path.
- Never cut corners on understanding the problem, trust-boundary validation, preventing data loss, security, or accessibility.

## Privacy & Open-Source Hygiene (Mandatory)

This repository is public on GitHub. Before finishing or committing, scan `git diff` and new files to guarantee zero leaks of:
- Personal names, usernames, emails, or machine-specific home paths (use relative paths or `~` / `$ANDROID_HOME`).
- Secrets, keystores, signing passwords, tokens, or internal URLs/IPs.
- Real user workout logs or personal metrics — all test/preview/seed data must use synthetic placeholders (e.g. `"Sample Workout"`, `"Exercise A"`).
