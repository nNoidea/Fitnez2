# Fitnez2

Android workout tracker (Kotlin, Jetpack Compose + Material 3, Room, Coroutines/Flow,
sealed localization in `core.localization`).

## Build, Test & Deploy

- Fast compile check: `./gradlew compileDebugKotlin --daemon`
- Targeted test(s): `./gradlew testDebugUnitTest --tests "<Package>.<Class>[.<method>]" --daemon`
- Repo-wide guard (privacy, paths, localization, structure, schemas, docs): `make guard`
- Static analysis (zero-baseline, `config/detekt.yml`): `make detekt`
- Full quality gate (`guard` + `detekt` + `lintDebug` + `testDebugUnitTest` + `koverVerifyDebug` + `koverLogDebug`): `make test`
- Coverage HTML report (when inspecting gaps): `make coverage-report`
- Install to emulator/device: `make dev-install` (debug) / `make install` (release)
- Check `Makefile` for canonical commands before inventing your own. `make test` runs automatically on `pre-commit` and `pre-push` (plus the release changelog check on `pre-push`).

## Enforce Programmatically First (Mandatory)

Prefer deterministic, mechanical checks over prose rules. Whenever you fix a bug, change a convention, or solve a recurring problem with the user, also think: **"How can we enforce this automatically so regressions or AI hallucinations can never reintroduce it?"**

- Add a targeted regression test under `app/src/test/java/` for bug fixes and edge cases.
- Add or extend a rule in [ArchitectureGuardTest.kt](app/src/test/java/com/nnoidea/fitnez2/ArchitectureGuardTest.kt) for Kotlin/architecture boundaries, or drop a new `check_*.py` (and optional `test_*.py`) in [scripts/checks/](scripts/checks/) — [scripts/checks/run.py](scripts/checks/run.py) auto-discovers and runs every check with zero wiring.
- Only add prose to `AGENTS.md` when a rule genuinely cannot be enforced programmatically.

## Verification Protocol (Confirm Everything, No Ceremony)

Never assume code compiles, passes tests, or looks right — **always confirm your change works before finishing**, using the right check for the change:

- Cover real behavior and edge cases (empty/boundary inputs, reactive Flow transitions, async Room/DataStore ordering — use `waitUntil` for async IO rather than assuming `waitForIdle()` waits for Room/DataStore).
- **Autonomous Android inspection**: The `android` CLI (`android` / `~/.local/bin/android`) is installed. Use it to render Compose `@Preview`s, inspect UI layouts/screenshots on an emulator, or check official Android docs whenever visual or runtime verification is needed. For device crash triage, dump errors directly: `adb logcat -d -s AndroidRuntime:E,FATAL:E`.

## Architecture & Conventions (Mandatory)

Read [ARCHITECTURE.md](ARCHITECTURE.md) before modifying screens, services, persistence, navigation, haptics, or feedback. Most rules are mechanically enforced by [scripts/checks/](scripts/checks/), [ArchitectureGuardTest.kt](app/src/test/java/com/nnoidea/fitnez2/ArchitectureGuardTest.kt), `detekt`, Android Lint, and Kover inside `make test`.