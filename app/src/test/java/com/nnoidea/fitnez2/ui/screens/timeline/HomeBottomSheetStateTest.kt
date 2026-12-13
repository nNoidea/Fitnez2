package com.nnoidea.fitnez2.ui.screens.timeline

import android.content.Context
import androidx.compose.ui.focus.FocusManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.WorkoutService
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import com.nnoidea.fitnez2.ui.RecordingHaptics
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.screens.workout.WorkoutBottomSheetState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeBottomSheetStateTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var recordService: RecordService
    private lateinit var exerciseService: ExerciseService
    private lateinit var workoutService: WorkoutService
    private lateinit var settingsService: SettingsService
    private lateinit var globalUiState: GlobalUiState
    private lateinit var testScope: CoroutineScope

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        recordService = RecordService(database)
        exerciseService = ExerciseService(database)
        workoutService = WorkoutService(database)
        settingsService = SettingsService(context)
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        globalUiState = GlobalUiState(scope = testScope, settingsService = settingsService)
    }

    @After
    fun tearDown() {
        testScope.cancel()
        database.close()
    }

    private fun dummyFocusManager() = object : FocusManager {
        override fun clearFocus(force: Boolean) { /* no-op */ }
        override fun moveFocus(focusDirection: androidx.compose.ui.focus.FocusDirection): Boolean = true
    }

    private fun createSheetState(scope: CoroutineScope = testScope): HomeBottomSheetState {
        return HomeBottomSheetState(
            scope = scope,
            recordService = recordService,
            workoutService = workoutService,
            exerciseService = exerciseService,
            settingsService = settingsService,
            keyboardController = null,
            focusManager = dummyFocusManager(),
            maxOffset = 1000f,
            minOffset = 0f,
            haptics = HapticEngine(RecordingHaptics())
        )
    }

    private fun createWorkoutSheetState(
        scope: CoroutineScope = testScope,
        onRecordCreated: (WorkoutRecordWithExercise) -> Unit = {}
    ): WorkoutBottomSheetState {
        return WorkoutBottomSheetState(
            scope = scope,
            exerciseService = exerciseService,
            recordService = recordService,
            workoutService = workoutService,
            settingsService = settingsService,
            keyboardController = null,
            focusManager = dummyFocusManager(),
            maxOffset = 1000f,
            minOffset = 0f,
            workoutId = null,
            haptics = HapticEngine(RecordingHaptics()),
            onRecordCreated = onRecordCreated
        )
    }

    @Test
    fun exerciseSelection_updatesSelectedExerciseAndName() = runBlocking {
        val squat = exerciseService.createExercise("Squat")
        val state = createSheetState()

        state.onExerciseSelected(squat, closeDialog = true)
        assertEquals(squat.id, state.selectedExerciseId)
        assertEquals("Squat", state.selectedExerciseName)
        assertNull(state.selectedWorkout)
    }

    @Test
    fun workoutSelection_updatesSelectedWorkoutAndExerciseName() = runBlocking {
        val bench = exerciseService.createExercise("Bench Press")
        val workout = workoutService.createWorkout("Chest Day")
        workoutService.addRecordToWorkout(workout.id, bench.id, sets = 3, reps = 10, weight = 80.0)

        val state = createSheetState()
        state.onWorkoutSelected(workout, closeDialog = true)

        assertNotNull(state.selectedWorkout)
        assertEquals(workout.id, state.selectedWorkout?.id)
        assertEquals("Chest Day", state.selectedExerciseName)
    }

    @Test
    fun collapseAndExpand_updatesOffsetAndIsExpanded() = runBlocking {
        val state = createSheetState()

        state.offsetY.snapTo(state.minOffset) // expanded position
        assertTrue(state.isExpanded)

        state.offsetY.snapTo(state.maxOffset) // collapsed position
        assertEquals(false, state.isExpanded)
    }

    @Test
    fun formFields_setPendingAndCommittedValues() = runBlocking {
        val state = createSheetState()

        state.onCommittedSetsChange("4")
        assertEquals("4", state.committedSets)

        state.onCommittedRepsChange("12")
        assertEquals("12", state.committedReps)

        state.onCommittedWeightChange("90")
        assertEquals("90", state.committedWeight)
    }

    @Test
    fun userExerciseSelection_isNotClobberedByLateInitialSessionLoad() = runBlocking {
        val exerciseA = exerciseService.createExercise("Exercise A")
        val exerciseB = exerciseService.createExercise("Exercise B")
        recordService.createRecord(exerciseA.id, sets = 2, reps = 8, weight = 40.0, date = 1_000L)
        recordService.createRecord(exerciseB.id, sets = 4, reps = 6, weight = 90.0, date = 2_000L)

        val scheduler = TestCoroutineScheduler()
        val queuedScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(scheduler))
        try {
            val workoutSheet = createWorkoutSheetState(scope = queuedScope)
            // User selects Exercise A while init's initializeLatestSession is still queued.
            workoutSheet.onExerciseSelected(exerciseA, closeDialog = false)

            withTimeout(3_000) {
                while (workoutSheet.committedWeight != "40.0") {
                    scheduler.runCurrent()
                    delay(10)
                }
            }
            // Drain any remaining init continuations to ensure they don't overwrite selection.
            repeat(5) {
                scheduler.runCurrent()
                delay(10)
            }

            assertEquals(exerciseA.id, workoutSheet.selectedExerciseId)
            assertEquals("Exercise A", workoutSheet.selectedExerciseName)
            assertEquals("40.0", workoutSheet.committedWeight)
        } finally {
            queuedScope.cancel()
        }
    }

    @Test
    fun workoutBottomSheet_onAddClickBeforeExercisesFlowEmits_resolvesFirstExercise() = runBlocking {
        val dips = exerciseService.createExercise("Dips")
        val scheduler = TestCoroutineScheduler()
        val queuedScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(scheduler))
        val created = CompletableDeferred<WorkoutRecordWithExercise>()
        try {
            val workoutSheet = createWorkoutSheetState(scope = queuedScope) {
                created.complete(it)
            }
            // Tap Add immediately before getAllExercisesFlow() has delivered Dips.
            assertNull(workoutSheet.selectedExerciseId)
            workoutSheet.onAddClick()

            val result = withTimeout(3_000) {
                while (!created.isCompleted) {
                    scheduler.runCurrent()
                    delay(10)
                }
                created.await()
            }
            assertEquals(dips.id, result.workoutRecord.exerciseId)
            assertEquals("Dips", result.exerciseName)
        } finally {
            queuedScope.cancel()
        }
    }
}
