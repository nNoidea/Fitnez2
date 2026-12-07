package com.nnoidea.fitnez2.ui.screens.workout

import android.content.Context
import androidx.compose.foundation.lazy.LazyListState
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.entities.WorkoutRecord
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.WorkoutService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkoutStateTest {

    private lateinit var database: AppDatabase
    private lateinit var exerciseService: ExerciseService
    private lateinit var workoutService: WorkoutService
    private lateinit var scope: CoroutineScope
    private var backCalled = false
    private val shownMessages = mutableListOf<String>()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        exerciseService = ExerciseService(database)
        workoutService = WorkoutService(database)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        backCalled = false
        shownMessages.clear()
    }

    @After
    fun tearDown() {
        scope.cancel()
        database.close()
    }

    private fun createState(workoutId: String? = null): WorkoutState {
        return WorkoutState(
            workoutId = workoutId,
            workoutService = workoutService,
            scope = scope,
            listState = LazyListState(),
            onBack = { backCalled = true },
            onShowMessage = { shownMessages.add(it) }
        )
    }

    private fun sampleItem(exerciseId: String, id: String = "wr-1"): WorkoutRecordWithExercise {
        return WorkoutRecordWithExercise(
            workoutRecord = WorkoutRecord(
                id = id,
                workoutId = "",
                exerciseId = exerciseId,
                sets = 3,
                reps = 10,
                weight = 60.0
            ),
            exerciseName = "Squat"
        )
    }

    @Test
    fun handleBack_branchesCoverCleanNameOnlyNoNameAndUnsaved() {
        val cleanState = createState()
        cleanState.handleBack()
        assertTrue(backCalled)
        assertNull(cleanState.dialogVariant)

        backCalled = false
        val nameOnly = createState()
        nameOnly.workoutName = "Push Day"
        nameOnly.handleBack()
        assertTrue(backCalled)
        assertNull(nameOnly.dialogVariant)

        backCalled = false
        val recordsNoName = createState()
        recordsNoName.workoutItems.add(sampleItem("ex-1"))
        recordsNoName.handleBack()
        assertFalse(backCalled)
        assertEquals(false, recordsNoName.dialogVariant)

        val unsavedBoth = createState()
        unsavedBoth.workoutName = "Push Day"
        unsavedBoth.workoutItems.add(sampleItem("ex-1"))
        unsavedBoth.handleBack()
        assertFalse(backCalled)
        assertEquals(true, unsavedBoth.dialogVariant)
    }

    @Test
    fun addUpdateDeleteRecord_updatesStateCorrectly() {
        val state = createState()
        val item = sampleItem("ex-1", id = "rec-1")
        state.addRecord(item)
        assertEquals(1, state.workoutItems.size)

        state.updateRecord(
            Record(
                id = "rec-1",
                exerciseId = "ex-1",
                sets = 5,
                reps = 5,
                weight = 100.0,
                date = 0L
            )
        )
        assertEquals(5, state.workoutItems[0].workoutRecord.sets)
        assertEquals(5, state.workoutItems[0].workoutRecord.reps)
        assertEquals(100.0, state.workoutItems[0].workoutRecord.weight, 0.01)

        state.deleteRecord("rec-1")
        assertTrue(state.workoutItems.isEmpty())
    }

    @Test
    fun onSaveClick_showsValidationMessagesAndSavesNewOrEditedWorkout() = runBlocking {
        val squat = exerciseService.createExercise("Squat")
        val existingWorkout = workoutService.createWorkout("Existing")

        val state = createState()
        state.onSaveClick()
        assertEquals(listOf(EnglishStrings.errorWorkoutNameBlank), shownMessages)

        shownMessages.clear()
        state.workoutName = "Leg Day"
        state.onSaveClick()
        assertEquals(listOf(EnglishStrings.errorWorkoutNoExercises), shownMessages)

        shownMessages.clear()
        state.workoutName = existingWorkout.name
        state.workoutItems.add(sampleItem(squat.id))
        assertFalse(state.performSave())
        assertEquals(1, shownMessages.size)

        state.workoutName = "Leg Day"
        assertTrue(state.performSave())
        val saved = workoutService.getWorkoutByName("Leg Day")!!
        val savedRecords = workoutService.getRecordsForWorkout(saved.id)
        assertEquals(1, savedRecords.size)

        val editState = createState(workoutId = saved.id)
        editState.loadInitial()
        assertEquals("Leg Day", editState.workoutName)
        assertFalse(editState.hasUnsavedChanges)
        editState.workoutName = "Leg Day Heavy"
        assertTrue(editState.hasUnsavedChanges)
        assertTrue(editState.performSave())
        assertEquals("Leg Day Heavy", workoutService.getWorkoutById(saved.id)?.name)
    }

    @Test
    fun deleteWorkoutFlow_requestsConfirmsDeletesAndRespectsNewWorkout() = runBlocking {
        val newState = createState(workoutId = null)
        assertFalse(newState.isEditingExisting)
        newState.requestDeleteWorkout()
        assertFalse(newState.showDeleteDialog)

        val squat = exerciseService.createExercise("Squat")
        val workout = workoutService.createWorkout("Upper")
        workoutService.addRecordToWorkout(workout.id, squat.id, sets = 3, reps = 10, weight = 80.0)

        val editState = createState(workoutId = workout.id)
        editState.loadInitial()
        assertTrue(editState.isEditingExisting)

        editState.requestDeleteWorkout()
        assertTrue(editState.showDeleteDialog)
        editState.dismissDeleteDialog()
        assertFalse(editState.showDeleteDialog)

        editState.requestDeleteWorkout()
        editState.confirmDeleteWorkout()

        withTimeout(3000) {
            while (!backCalled) delay(10)
        }
        assertFalse(editState.showDeleteDialog)
        assertTrue(backCalled)
        assertNull(workoutService.getWorkoutById(workout.id))
        assertTrue(workoutService.getRecordsForWorkout(workout.id).isEmpty())
    }

    @Test
    fun pruneDeletedExercises_removesOrphanedWorkoutItems() {
        val state = createState()
        state.addRecord(sampleItem("ex-1", id = "wr-1"))
        state.addRecord(sampleItem("ex-2", id = "wr-2"))

        state.pruneDeletedExercises(setOf("ex-2"))

        assertEquals(1, state.workoutItems.size)
        assertEquals("ex-2", state.workoutItems.first().workoutRecord.exerciseId)
    }

    @Test
    fun moveRecord_reordersDraftAndPersistsExactOrderOnSave() = runBlocking {
        val bench = exerciseService.createExercise("Bench Press")
        val squat = exerciseService.createExercise("Squat")
        val state = createState()
        state.workoutName = "PushPull"
        state.addRecord(sampleItem(bench.id, id = "wr-b1").copy(exerciseName = "Bench Press"))
        state.addRecord(sampleItem(bench.id, id = "wr-b2").copy(exerciseName = "Bench Press"))
        state.addRecord(sampleItem(squat.id, id = "wr-s1").copy(exerciseName = "Squat"))
        // addRecord inserts at index 0 -> [wr-s1, wr-b2, wr-b1]
        assertEquals(listOf("wr-s1", "wr-b2", "wr-b1"), state.workoutItems.map { it.workoutRecord.id })

        // Guards: same-index and out-of-bounds are no-ops
        state.moveRecord(0, 0)
        state.moveRecord(-1, 1)
        state.moveRecord(0, 99)
        assertEquals(listOf("wr-s1", "wr-b2", "wr-b1"), state.workoutItems.map { it.workoutRecord.id })

        // Move bottom row (wr-b1) to middle (index 1) -> [wr-s1, wr-b1, wr-b2]
        state.moveRecord(2, 1)
        assertEquals(listOf("wr-s1", "wr-b1", "wr-b2"), state.workoutItems.map { it.workoutRecord.id })
        assertTrue(state.performSave())

        val saved = workoutService.getWorkoutByName("PushPull")!!
        val reloadState = createState(workoutId = saved.id)
        reloadState.loadInitial()
        assertEquals(
            listOf("Squat", "Bench Press", "Bench Press"),
            reloadState.workoutItems.map { it.exerciseName }
        )
        assertEquals(listOf(0, 1, 2), reloadState.workoutItems.map { it.workoutRecord.orderNumber })
        assertFalse(reloadState.hasUnsavedChanges)

        reloadState.moveRecord(0, 2)
        assertTrue(reloadState.hasUnsavedChanges)
        assertTrue(reloadState.performSave())

        val reloadedAfterEdit = workoutService.getRecordsForWorkout(saved.id)
        assertEquals(
            listOf("Bench Press", "Bench Press", "Squat"),
            reloadedAfterEdit.map { it.exerciseName }
        )
    }
}
