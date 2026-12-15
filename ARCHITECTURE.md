# Fitnez2 Architecture

> **Living Contract:** This document defines the single canonical architecture for Fitnez2.
> Every rule here is mechanically enforced by [scripts/checks/](scripts/checks/),
> [ArchitectureGuardTest.kt](app/src/test/java/com/nnoidea/fitnez2/ArchitectureGuardTest.kt),
> [detekt](config/detekt.yml) (zero baseline), Android Lint, and Kover (`minBound = 80%`).
> If an architectural boundary or convention intentionally changes, update **both** this file and
> the corresponding guard (`ArchitectureGuardTest.kt` / `scripts/checks/`) in the same commit.

---

## 1. Layer & Dependency Graph

Dependencies flow strictly downward. Cycles and upward imports fail `ArchitectureGuardTest`.

```text
MainActivity (Android Entry Point + AppContainer root)
    │
    ▼
ui/ (Jetpack Compose screens, state holders, components, navigation, theme)
    │
    ▼
service/ (Use-case facades, AppContainer, BackupService, SettingsService)
    │
    ├──▶ data/ (Room AppDatabase, DAOs, Entities, Models, DataStore SettingsRepository, DatabaseSeeder)
    ├──▶ verification/ (Pure input/domain validators: ExerciseVerifier, RecordVerifier, WorkoutVerifier)
    └──▶ core/ (Pure utilities, RotationMode, FontMode, TimeUtils, ValidateAndCorrect, localization/)
```

### Forbidden Cross-Layer Dependencies
- `core/` MUST NOT import `data`, `service`, `ui`, `verification`, `MainActivity`, or `androidx.compose.*` (exception: `core/localization/AppStrings.kt` uses Compose `mutableStateOf` for reactive language switching).
- `data/` MUST NOT import `service`, `ui`, `MainActivity`, or `androidx.compose.*`.
- `verification/` MUST NOT import `data`, `service`, `ui`, `MainActivity`, or `androidx.compose.*`.
- `service/` MUST NOT import `ui`, `MainActivity`, or `androidx.compose.*`.
- `ui/` MUST NOT import `AppDatabase`, `data.dao`, `SettingsRepository`, `DatabaseSeeder`, `StressTestManager`, or `MainActivity` (`ui/` may import `data.entities.*`, `data.models.*`, `service.*`, `verification.*`, and `core.*`).

---

## 2. Where Does New Code Go?

| What you are adding | Package / File pattern | Rules |
| :--- | :--- | :--- |
| New screen | `ui/screens/<feature>/<Feature>Screen.kt` + `<Feature>State.kt` | Keep `<Feature>Screen.kt` declarative and thin; register route in `AppPage` + `FitnezApp`. |
| Screen state / actions | `ui/screens/<feature>/<Feature>State.kt` | `@Stable` state holder + `remember<Feature>State(...)`. Unit-test under `test/.../ui/screens/<feature>/`. |
| Pure screen calculations | `ui/screens/<feature>/<Feature>Logic.kt` | Pure Kotlin functions (no Compose/Android Context). Unit-test directly with JUnit. |
| Reusable UI widget | `ui/components/<category>/<Component>.kt` | Include `@Preview`; keep business logic out. |
| Database use-case / facade | `service/<Domain>Service.kt` | Expose via `AppContainer` and `Local*Service` in `ui/common/AppServiceProvider.kt`. |
| Table / query / preference | `data/entities/`, `data/dao/`, `data/SettingsRepository.kt` | Room changes require exported schema + explicit `Migration`. |
| Domain validation | `verification/<Domain>Verifier.kt` | Pure functions using `require(...)` + `globalLocalization` messages. |
| User-facing strings | `core/localization/EnStrings.kt` + all `*Strings.kt` | Zero hardcoded UI strings in Compose or services. |

---

## 3. Canonical Screen Pattern

Every screen follows the same structure:
1. **`<Feature>Screen.kt`**: Thin `@Composable` reading state from `remember<Feature>State(...)`, rendering layout and small private sub-composables (`<= 120` lines per function per `detekt`).
2. **`<Feature>State.kt`**: `@Stable` state holder class + `remember<Feature>State(...)` composable that binds `Local*Service` and `LocalGlobalUiState.current`, collects flows, and executes async actions.
3. **`<Feature>Logic.kt`** *(optional)*: Pure Kotlin functions for sorting, bucketing, grid math, or formatting.

---

## 4. Dependency Wiring

- **`service/AppContainer.kt`** is the single composition root for all services (`exerciseService`, `recordService`, `workoutService`, `settingsService`, `backupService`, `autoBackupService`, `stressTestService`).
- **`MainActivity.kt`** instantiates `SettingsService`, `GlobalUiState`, `AppDatabase`, and `AppContainer` once, then renders `FitnezApp(...)`.
- **`ui/common/ProvideGlobalUiState.kt`** provides `LocalGlobalUiState` and delegates to `ProvideAppServices(container)` in `ui/common/AppServiceProvider.kt`.
- **`GlobalUiState`** is strictly an instance passed down via `LocalGlobalUiState` (no static singleton registry or `emitToAll` global bus).

---

## 5. "One Way Only" Rules

1. **Navigation**: All routes, argument names, and route builders live in `AppPage` (`ui/navigation/AppPage.kt`) and are wired in `FitnezApp` (`ui/navigation/FitnezApp.kt`). Screens navigate via callback lambdas; never launch `Intent(..., MainActivity::class.java)` from `ui/`.
2. **User Feedback**:
   - Transient banners/errors/undo prompts go through `LocalGlobalUiState.current.showSnackbar(...)` rendered by the single root `SnackbarHost` inside `ProvideGlobalUiState`.
   - Dialog form validation errors render inline via Material 3 `TextField` `isError` + `supportingText`.
   - **`Toast.makeText` is forbidden.**
3. **Haptics** — Route explicit feedback through `HapticEngine` (`ui/components/haptics/HapticEngine.kt`), which maps interactions to Compose `HapticFeedbackType` using `LocalHapticFeedback`. Let Compose controls such as `combinedClickable` provide their own long-press feedback. Leave hardware support and user settings to the platform. Do not use View feedback constants, vibrator APIs, or the vibration permission.
4. **Settings**: DataStore keys live in `SettingsRepository`, exposed through `SettingsService`, and bound to UI via `GlobalUiState` or `<Feature>State`. Use typed constants/enums (`RotationMode`, `FontMode`) while preserving existing DataStore wire values for user upgrade compatibility.
5. **Localization**: All user-facing strings live in `EnStrings` and all language overrides in `core/localization/`.
6. **Material 3 Expressive**: `Fitnez2Theme` uses stable Material 3 `1.5.0` (`MaterialExpressiveTheme` + `MotionScheme.expressive()`). Prefer native Expressive components (`LinearWavyProgressIndicator`, `CircularWavyProgressIndicator`, `ButtonGroupDefaults`, `ToggleButton`) over hand-rolled equivalents.
7. **Database Safety**:
   - `AppDatabase` MUST set `exportSchema = true` with schemas committed under `app/schemas/`.
   - **Never** use `fallbackToDestructiveMigration`. Every schema version bump MUST include a tested Room `Migration`.
   - Timeline and filtered history share the Paging 3 configuration in `RecordService.history`. Room provides ordered `PagingSource` queries and invalidates them on writes. `UiSignal` carries scroll and reset requests only.
   - `RecordListStateImpl` uses `PagingDataPresenter` to group the loaded records into workout days. Match visible card keys to record positions before reporting access to Paging, since headers and collapsed groups change list indices.
8. **Quality Gates (`make test`)**:
   - `python3 -B ./scripts/checks/run.py` (`make guard`): auto-discovers all `scripts/checks/check_*.py` modules and `test_*.py` self-tests (privacy/external-path/secret scan, localization parity & hardcoded UI strings, canonical screen/state/logic structure, Room schema & migration completeness, and doc link sanity).
   - Kotlin compiler **`-Werror`** (`allWarningsAsErrors = true` across all Kotlin compile tasks — debug, release, and unit tests).
   - `./gradlew detekt` with **zero baseline** (no `app/detekt-baseline.xml`), including `coroutines`, `potential-bugs`, and **`io.nlopez.compose.rules:detekt`** Compose correctness/performance checks.
   - `./gradlew lintDebug` with **`warningsAsErrors = true`** and `abortOnError = true` (version-update notices disabled so only real code/manifest issues gate the build).
   - `./gradlew testDebugUnitTest` (includes `ArchitectureGuardTest` & `VersionSyncTest`)
   - `./gradlew koverVerifyDebug` (enforces minimum line coverage floor `>= 80%`)
9. **Forbidden Production Primitives**: Never use `GlobalScope`, `Thread.sleep(...)`, `runBlocking`, `println(...)` / `print(...)`, or non-null assertions (`!!`) inside `app/src/main/java/`.

---

## 6. Testing Contract

1. **Single Unified Suite**: All tests live under `app/src/test/java/` (pure JUnit + Robolectric + Compose UI Test); `make test` runs the full quality gate (`detekt`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug`, `koverLogDebug`), while `./gradlew testDebugUnitTest` runs just the test suite.
2. **No Legacy Instrumented Directory**: `app/src/androidTest/` MUST stay removed; only reintroduce device tests alongside an explicit update to `ARCHITECTURE.md` and `ArchitectureGuardTest.kt`.
3. **Zero Skipped Tests**: `@Ignore` is forbidden in `app/src/test/` — fix or delete broken tests instead of skipping them.
4. **Coverage Floor**: Kover enforces `>= 80%` minimum line coverage (`koverVerifyDebug`).
5. **Deterministic Execution**: Unit, state, service, and Compose UI tests MUST share a `StandardTestDispatcher` across Compose (`createDeterministicComposeRule`), Room (`createTestDatabase`), `AppContainer`, and in-memory DataStore (`createTestSettingsService` / `InMemoryPreferencesDataStore`) from `TestHarness.kt`. Never use `Dispatchers.IO`, `Dispatchers.Default`, `delay(...)`, `Thread.sleep`, `context.dataStore`, or `SettingsService(context)` in tests. Only the explicit `data/` smoke tests (`DatabaseIntegrationTest`, `DatabaseSeederTest`, `StressTestManagerTest`) may exercise Room's default background executor via raw `inMemoryDatabaseBuilder`.
