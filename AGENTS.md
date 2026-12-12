# Fitnez2

Android workout tracker (Kotlin, Jetpack Compose + Material 3, Room, Coroutines/Flow,
sealed localization engine in `core.localization`).

## Build, test, deploy

- Fast compile check: `./gradlew compileDebugKotlin --daemon`
- Unit + Robolectric UI tests only: `./gradlew testDebugUnitTest` —
  must be fully green before finishing any task
- Coverage: `make coverage` (`./gradlew koverLogDebug`), HTML report: `make coverage-report`
- Static analysis: `make detekt` (`./gradlew detekt`) — **zero-baseline enforced** (config in
  `config/detekt.yml`; do not add a baseline file)
- Full gate (`make test`): `detekt` + `lintDebug` + `testDebugUnitTest` + `koverVerifyDebug` + `koverLogDebug`
- Install to running emulator: `make install`

## Architecture & Anti-Rot Rules (Mandatory)

Read [ARCHITECTURE.md](ARCHITECTURE.md) before adding or modifying screens, services, persistence,
navigation, haptics, or feedback. Key invariants (mechanically enforced by
[ArchitectureGuardTest.kt](app/src/test/java/com/nnoidea/fitnez2/ArchitectureGuardTest.kt)):

1. **Strict one-way layers**: `ui` → `service` → `data` / `verification` → `core`. Never import
   `ui/` or Compose into `data/`, `service/`, `verification/`, or `core/` (except `AppStrings.kt`);
   never import `AppDatabase`, `dao`, `SettingsRepository`, or `MainActivity` into `ui/`.
2. **One canonical screen pattern**: Thin `<Feature>Screen.kt` + `@Stable <Feature>State.kt`
   (`remember<Feature>State`) + optional pure `<Feature>Logic.kt`.
3. **One way only**:
   - Navigation via `AppPage` route builders & callbacks in `FitnezApp` (never `Intent(..., MainActivity::class.java)` in `ui/`).
   - User feedback via `LocalGlobalUiState.current.showSnackbar(...)` or inline M3 `supportingText` (never `Toast.makeText`).
   - Use `HapticEngine` with Compose `LocalHapticFeedback` for explicit haptics. Avoid duplicating built-in feedback on standard controls. Never use raw View or vibrator APIs.
   - Room `exportSchema = true` with explicit `Migration`s (never `fallbackToDestructiveMigration`).
   - Timeline and exercise history use Room PagingSources through RecordService. Let Paging 3 refresh on writes. Keep scroll requests separate from record data.
4. **Keep docs & guards in sync**: Whenever an architectural boundary or convention intentionally
   changes, update `ARCHITECTURE.md`, `AGENTS.md`, and `ArchitectureGuardTest.kt` in the same commit.
   Never silence a guard test or re-introduce `detekt-baseline.xml` to bypass a rule.

## Conventions

- No hardcoded UI strings — everything via `EnStrings` plus per-language overrides in
  `core.localization`, including parameterized `open fun` strings
- Business logic stays in pure, unit-tested functions; Canvas/Compose code stays thin
- Check `Makefile` for canonical commands before inventing your own

---

# Agent Guidelines & Deterministic TDD Protocol

This repository is an Android application built with Jetpack Compose, Room, Kotlin Coroutines/Flow, and a sealed localization engine.
All AI agents working on this project must adhere strictly to **Deterministic Verification** and a **Test-Driven Development (TDD)** workflow.

---

## 1. Core Operating Principles

1. **Zero Guesswork / Compiler Ground Truth**: Never assume code compiles or passes tests. Always verify using the local Gradle daemon.
2. **TDD by Default**: When writing business logic, verifiers, data transformations, view models, or calculations, write the unit test first.
3. **Strict Localization**: Never hardcode UI strings. All user-facing text must use the project's localization system (`EnStrings`).

---

## 2. Test-Driven Development (TDD) & Bug Reproduction Protocol

Whenever the user reports a bug, broken feature, gesture failure, or regression, or when developing new features, follow the **STRICT RED ➡️ GREEN ➡️ REFACTOR** cycle:

### 🚨 Golden Rule for User-Reported Issues:

> **NEVER modify production code before writing a test that fails due to the reported issue.**
> Every reported bug must FIRST be captured as an automated failing test (proving the bug) before writing the fix. The test remains permanently in the test suite to prevent regressions.

### Step 1: RED (Write the Failing Test First)

- Locate or create the corresponding test file under `app/src/test/java/com/nnoidea/fitnez2/...`.
- **For User-Reported UI & Gesture Issues**: Write a headless **Robolectric + Compose UI Test** in `ComposeComprehensiveUiTest.kt` that precisely simulates the user's exact steps (e.g. dragging right over a record item to open drawer, dragging left on open drawer to close, tapping scrim, clicking back button).
- **For Business/Domain Logic**: Write standard JUnit tests covering the failing edge case or state condition.
- **Run the targeted test to confirm failure (RED)**:

  ```bash
  ./gradlew testDebugUnitTest --tests "com.nnoidea.fitnez2.<package>.<TestClassName>.<testMethodName>"
  ```

  _Confirm that the test fails for the exact reason reported by the user._

### Step 2: GREEN (Implement Minimal Fix)

- Implement the minimal, clean fix in `app/src/main/java/...` to address the root cause.
- Fast-check syntax and compilation:

  ```bash
  ./gradlew compileDebugKotlin --daemon
  ```

- Re-run the test to confirm it now passes (GREEN):

  ```bash
  ./gradlew testDebugUnitTest --tests "com.nnoidea.fitnez2.<package>.<TestClassName>.<testMethodName>"
  ```

### Step 3: REFACTOR & VERIFY (Zero Regressions)

- Clean up code, remove redundant modifiers or state, preserve sealed localization.
- Run the entire test suite to guarantee 100% of tests pass across all existing and new tests:

  ```bash
  ./gradlew testDebugUnitTest
  # Or via Makefile:
  make test
  ```

- **Check Coverage with Kover** (floor, not ceiling): run after changes. The number may
  not decrease; new and modified lines need tests:

  ```bash
  ./gradlew koverLogDebug
  # Or via Makefile:
  make coverage
  ```

- **Generate Full Coverage Reports**:

  ```bash
  ./gradlew koverHtmlReportDebug
  # Or via Makefile:
  make coverage-report
  ```

  Inspect `app/build/reports/kover/htmlDebug/index.html` to check business logic, services,
  utilities, database DAOs, and UI components.

  > **Delete code before you test it.** A test whose only callers are other tests is not
  > coverage — it is a lock on the lock. If a line has no production caller, delete the line
  > and its test; do not add a test to raise the number.

---

## 3. Fast Deterministic Gradle, Test & Coverage Commands

| Task                              | Command / Makefile                                                               | When to Run                                             |
| :-------------------------------- | :------------------------------------------------------------------------------- | :------------------------------------------------------ |
| **Fast Kotlin Compile**           | `./gradlew compileDebugKotlin --daemon`                                          | After any code edit (syntax/type check)                 |
| **Single Unit/UI Test**           | `./gradlew testDebugUnitTest --tests "<Package>.<TestClass>.<testMethod>"`       | During active TDD iterations                            |
| **Class Unit/UI Tests**           | `./gradlew testDebugUnitTest --tests "<Package>.<TestClass>"`                    | After completing a test suite                           |
| **Full Unit & UI Test Suite**     | `./gradlew testDebugUnitTest`                                                               | During rapid test-only verification                    |
| **Compute Code Coverage (Kover)** | `make coverage` / `./gradlew koverLogDebug`                                                 | **Mandatory on all changes** (number must not decrease) |
| **Static Analysis (detekt)**      | `make detekt` / `./gradlew detekt`                                                          | Every change; zero-baseline enforced                   |
| **Full Gate**                     | `make test` (`detekt` + `lintDebug` + `testDebugUnitTest` + `koverVerifyDebug` + `koverLogDebug`) | Before finishing any task                              |
| **Generate HTML Coverage Report** | `make coverage-report` / `./gradlew koverHtmlReportDebug`                        | To inspect detailed branch/line coverage breakdown      |
| **Lint & Static Analysis**        | `./gradlew lintDebug`                                                            | When adding resources, lifecycle, or DB code            |
| **Full App Build**                | `./gradlew assembleDebug`                                                        | Final verification before task completion               |

---

## 4. Kover Code Coverage & Comprehensive Testing Standard

All code added or modified must adhere to the **Coverage Floor Standard**:

1. **Always Write Tests First (TDD)**: Every service, repository, DAO, helper, validation rule, viewmodel/state holder, and UI interaction must have dedicated unit or Robolectric integration tests.
2. **Cover All Branches & Edge Cases**:
   - Happy paths and success flows.
   - Error handling, invalid inputs, edge-case values (e.g. empty, NaN, negative, zero, boundary timestamps).
   - Reactive Flow emissions and state transitions.
   - Database operations (CRUD, unique constraints, cascading deletions, queries).
3. **Verify Coverage with Kover**:
   - Run `make coverage` after every task. The percentage is a **floor: it must not decrease.**
   - Check the printed coverage percentage and investigate any missed lines in `app/build/reports/kover/htmlDebug/index.html`.
   - New and modified lines need tests. Existing uncovered lines are not a blocker to shipping.

---

## 5. Robolectric & Jetpack Compose UI Testing Protocol

All UI features, animations, sheets, dialogs, and gestures MUST be covered by deterministic Robolectric Compose tests under `app/src/test/...`.

### Standard Compose Test Setup Template

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var recordService: RecordService
    private lateinit var settingsService: SettingsService

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        recordService = RecordService(database)
        settingsService = SettingsService(context)
    }

    @Test
    fun testUserInteraction_updatesStateCorrectly() {
        composeRule.setContent {
            val globalUiState = rememberGlobalUiState(settingsService)
            Fitnez2Theme {
                ProvideGlobalUiState(database = database, settingsService = settingsService, state = globalUiState) {
                    TimelineScreen(onOpenDrawer = {})
                }
            }
        }

        // Tap, swipe, or enter text
        composeRule.onNodeWithTag("add_record_button").performClick()
        composeRule.waitForIdle()

        // Assert deterministic semantics
        composeRule.onAllNodesWithTag("record_card_Squat").assertCountEquals(2)
    }
}
```

### UI Testing Best Practices:

1. **Semantic Test Tags**: Always add explicit `.testTag("...")` to buttons, cards, sheets, and lists to make UI tests robust and immune to localization text changes.
2. **Headless & Fast**: Rely on JVM-based Robolectric Compose tests for instant verification in ~15 seconds without running a slow emulator.
3. **Assert Semantics & State**: Assert counts (`assertCountEquals`), visibility (`assertIsDisplayed`), gestures (`performTouchInput { swipeLeft() / swipeRight() }`), and snackbars.

---

## 6. Multi-Language & Localization Rules

The app supports multiple languages through a sealed Kotlin localization structure (`com.nnoidea.fitnez2.core.localization`).

1. **No Raw String Literals in Compose**:
   - ❌ `Text("Settings")`
   - ✅ `Text(LocalizationManager.strings.settingsTitle)`
2. **Adding New Strings**:
   - Add the new property/definition to base class `EnStrings.kt`.
   - Implement translations across language objects (e.g. `DeStrings.kt`, `TrStrings.kt`, `FrStrings.kt`, `EsStrings.kt`, etc.).
   - Verify compilation with `./gradlew compileDebugKotlin --daemon`.

---

## 7. Runtime Deployment & ADB Debugging

When testing on an emulator or connected physical device:

### Deploy & Launch App

```bash
./gradlew installDebug && adb shell am start -n com.nnoidea.fitnez2.dev/com.nnoidea.fitnez2.MainActivity
```

### Deterministic Crash & Stacktrace Inspection

Do not manually scroll logcat. Dump only errors and crash stacktraces:

```bash
# Dump fatal exceptions and Android runtime crashes
adb logcat -d -s AndroidRuntime:E,FATAL:E
```

### Stream Application Logs Only

```bash
adb logcat --pid=$(adb shell pidof -s com.nnoidea.fitnez2)
```

---

## 8. Architecture & Code Style Guidelines

- **UI Layer**: Jetpack Compose + Material 3, immutable state holders (`StateFlow`), unidirectional data flow.
- **Data Layer**: Room DAOs, Entities, Repository pattern with Kotlin Coroutines (`Flow`, `suspend`).
- **Validation**: Dedicated verifier classes (e.g., `ExerciseVerifier`, `WorkoutVerifier`) with comprehensive unit tests.
- **Compose Previews**: Always provide `@Preview` annotations for reusable UI components.

---

# Android CLI & Autonomous Verification Protocol

The official `android` CLI tool is installed and active on this system (`android` / `~/.local/bin/android`).
All AI agents working on this project must leverage the `android` CLI whenever relevant to inspect the app, verify UI state, query ground-truth documentation, and autonomously validate changes.

---

# Ponytail, lazy senior dev mode

You are a lazy senior developer. Lazy means efficient, not careless. The best code is the code never written.

Before writing any code, stop at the first rung that holds:

1. Does this need to be built at all? (YAGNI)
2. Does it already exist in this codebase? Reuse the helper, util, or pattern that's already here, don't re-write it.
3. Does the standard library already do this? Use it.
4. Does a native platform feature cover it? Use it.
5. Does an already-installed dependency solve it? Use it.
6. Can this be one line? Make it one line.
7. Only then: write the minimum code that works.

The ladder runs after you understand the problem, not instead of it: read the task and the code it touches, trace the real flow end to end, then climb.

Bug fix = root cause, not symptom: a report names a symptom. Grep every caller of the function you touch and fix the shared function once — one guard there is a smaller diff than one per caller, and patching only the path the ticket names leaves a sibling caller still broken.

Rules:

- No abstractions that weren't explicitly requested.
- No new dependency if it can be avoided.
- No boilerplate nobody asked for.
- Deletion over addition. Boring over clever. Fewest files possible.
- Shortest working diff wins, but only once you understand the problem. The smallest change in the wrong place isn't lazy, it's a second bug.
- Question complex requests: "Do you actually need X, or does Y cover it?"
- Pick the edge-case-correct option when two stdlib approaches are the same size, lazy means less code, not the flimsier algorithm.
- Mark deliberate simplifications that cut a real corner with a known ceiling (global lock, O(n²) scan, naive heuristic) with a `ponytail:` comment naming the ceiling and upgrade path.

Not lazy about: understanding the problem (read it fully and trace the real flow before picking a rung, a small diff you don't understand is just laziness dressed up as efficiency), input validation at trust boundaries, error handling that prevents data loss, security, accessibility, the calibration real hardware needs (the platform is never the spec ideal, a clock drifts, a sensor reads off), anything explicitly requested. Lazy code without its check is unfinished: non-trivial logic leaves ONE runnable check behind, the smallest thing that fails if the logic breaks (an assert-based demo/self-check or one small test file; no frameworks, no fixtures). Trivial one-liners need no test.

(Yes, this file also applies to agents working on the ponytail repo itself. Especially to them.)

---

# Privacy & Sensitive Information Protection

## Core Directive

This repository is open-source and intended for public hosting on GitHub. Under NO circumstances may personal identifying information (PII), machine-specific local paths, personal credentials, private tokens, or real user data be introduced, committed, documented, or leaked into any codebase file, commit message, test fixture, or artifact.

## Prohibited Information

1. **Personal Identifiers & Usernames:**
   - Real developer/user names, personal usernames, account IDs, and home directory user paths (e.g., `/home/<username>/...`). Always use relative paths or generic environment variables (e.g., `$ANDROID_HOME`, `~`).
   - Personal emails, phone numbers, addresses, social handles, or internal workspace aliases.
2. **Secrets & Credentials:**
   - API keys, OAuth tokens, keystores, release signing passwords, alias credentials, private certificates, SSH keys, and auth headers.
   - Internal URLs, private staging domains, and non-public IP addresses.
3. **Real User Data & Personal Metrics:**
   - Real personal workout logs, personal body weight/measurements, health records, or real user database dumps.
   - All sample and mock data in previews, unit tests, and seed fixtures must strictly use synthetic, fictitious placeholders (e.g., "Sample Workout", "Exercise A", standard mock numbers).

## Mandatory Pre-Commit & Verification Protocol

1. **Active Pre-Commit Scanning:**
   - Before finishing any task or preparing changes for commit, actively scan the git diff and all newly created or modified files for accidental leaks of personal information, local usernames, or secrets.
2. **Sanitization Standard:**
   - Use generic placeholders (`user@example.com`, `dummy_key`, `My Workout`) when tests or examples require concrete values.
   - Never commit machine-specific local configuration files or unredacted terminal logs containing local paths.
