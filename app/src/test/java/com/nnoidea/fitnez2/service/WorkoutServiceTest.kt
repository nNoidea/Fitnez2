package com.nnoidea.fitnez2.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.data.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkoutServiceTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var database: AppDatabase
    private lateinit var workoutService: WorkoutService
    private lateinit var exerciseService: ExerciseService
    private lateinit var exerciseId: String

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = createTestDatabase(context, testDispatcher)
        workoutService = WorkoutService(database)
        exerciseService = ExerciseService(database)

        exerciseId = runDeterministic(testDispatcher) {
            exerciseService.createExercise("Bench Press").id
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createWorkout_validName_persistsSuccessfully() = runTest(testDispatcher) {
        val workout = workoutService.createWorkout("Push Day A")
        assertNotNull(workout.id)
        assertEquals("Push Day A", workout.name)

        val retrieved = workoutService.getWorkoutById(workout.id)
        assertEquals("Push Day A", retrieved?.name)
    }

    @Test
    fun createWorkout_duplicateName_throwsIllegalArgumentException() = runTest(testDispatcher) {
        workoutService.createWorkout("Leg Day")
        try {
            workoutService.createWorkout("Leg Day")
            fail("Expected exception for duplicate workout name")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    @Test
    fun addRecordToWorkout_andGetRecordsForWorkout() = runTest(testDispatcher) {
        val workout = workoutService.createWorkout("Full Body")
        val wr = workoutService.addRecordToWorkout(workout.id, exerciseId, sets = 4, reps = 8, weight = 80.0)

        assertEquals(workout.id, wr.workoutId)
        assertEquals(exerciseId, wr.exerciseId)
        assertEquals(4, wr.sets)

        val recordsList = workoutService.getRecordsForWorkout(workout.id)
        assertEquals(1, recordsList.size)
        assertEquals("Bench Press", recordsList[0].exerciseName)
    }

    @Test
    fun updateWorkout_andDeleteWorkout() = runTest(testDispatcher) {
        val workout = workoutService.createWorkout("Upper Body")
        workoutService.updateWorkout(workout.copy(name = "Upper Body Heavy"))

        val retrieved = workoutService.getWorkoutByName("Upper Body Heavy")
        assertNotNull(retrieved)

        workoutService.deleteWorkout(retrieved!!)
        assertNull(workoutService.getWorkoutById(workout.id))
    }

    @Test
    fun updateWorkout_nameWithSurroundingWhitespace_persistsTrimmedName() = runTest(testDispatcher) {
        val workout = workoutService.createWorkout("Leg Day")
        workoutService.updateWorkout(workout.copy(name = "  Leg Day Hard  "))

        val retrieved = workoutService.getWorkoutById(workout.id)
        assertEquals("Leg Day Hard", retrieved?.name)
    }

    @Test
    fun updateWorkout_blankName_throws() = runTest(testDispatcher) {
        val workout = workoutService.createWorkout("Pull Day")
        try {
            workoutService.updateWorkout(workout.copy(name = "   "))
            fail("Expected IllegalArgumentException for blank name")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    @Test
    fun deleteAllWorkouts_clearsAll() = runTest(testDispatcher) {
        workoutService.createWorkout("Workout 1")
        workoutService.createWorkout("Workout 2")
        assertEquals(2, workoutService.getAllWorkouts().size)

        workoutService.deleteAllWorkouts()
        assertEquals(0, workoutService.getAllWorkouts().size)
    }

    @Test
    fun emptyWorkoutIdsFlow_tracksWorkoutsBecomingEmptyAfterExerciseDeletion() = runTest(testDispatcher) {
        val dips = exerciseService.createExercise("Dips")
        val workout = workoutService.createWorkout("Upper")
        workoutService.addRecordToWorkout(workout.id, dips.id, sets = 3, reps = 10, weight = 20.0)

        assertFalse(workout.id in workoutService.getEmptyWorkoutIdsFlow().first())

        exerciseService.deleteExercise(dips.id)

        assertTrue(workout.id in workoutService.getEmptyWorkoutIdsFlow().first())
    }

    @Test
    fun getRecordsForWorkout_ordersByOrderNumberAscending() = runTest(testDispatcher) {
        val squat = exerciseService.createExercise("Squat")
        val dips = exerciseService.createExercise("Dips")
        val workout = workoutService.createWorkout("Ordered Plan")

        workoutService.addRecordToWorkout(workout.id, squat.id, sets = 3, reps = 8, weight = 100.0, orderNumber = 2)
        workoutService.addRecordToWorkout(workout.id, exerciseId, sets = 3, reps = 10, weight = 80.0, orderNumber = 0)
        workoutService.addRecordToWorkout(workout.id, dips.id, sets = 3, reps = 12, weight = 20.0, orderNumber = 1)

        val records = workoutService.getRecordsForWorkout(workout.id)
        assertEquals(listOf("Bench Press", "Dips", "Squat"), records.map { it.exerciseName })
        assertEquals(listOf(0, 1, 2), records.map { it.workoutRecord.orderNumber })
    }
}
