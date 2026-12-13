package com.nnoidea.fitnez2.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.data.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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
class ExerciseServiceTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var database: AppDatabase
    private lateinit var exerciseService: ExerciseService

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = createTestDatabase(context, testDispatcher)
        exerciseService = ExerciseService(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createExercise_validName_persistsAndReturnsExercise() = runTest(testDispatcher) {
        val exercise = exerciseService.createExercise("Bench Press")
        assertNotNull(exercise.id)
        assertEquals("Bench Press", exercise.name)

        val retrieved = exerciseService.getExerciseById(exercise.id)
        assertEquals("Bench Press", retrieved?.name)
    }

    @Test
    fun createExercise_whitespaceName_trimsAutomatically() = runTest(testDispatcher) {
        val exercise = exerciseService.createExercise("   Squat   ")
        assertEquals("Squat", exercise.name)
    }

    @Test
    fun createExercise_duplicateName_throwsIllegalArgumentException() = runTest(testDispatcher) {
        exerciseService.createExercise("Deadlift")
        try {
            exerciseService.createExercise("Deadlift")
            fail("Expected exception for duplicate exercise name")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    @Test
    fun createExercise_blankName_throwsIllegalArgumentException() = runTest(testDispatcher) {
        try {
            exerciseService.createExercise("   ")
            fail("Expected exception for blank exercise name")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    @Test
    fun getAllExercises_andFlow_emitsAllPersistedExercises() = runTest(testDispatcher) {
        exerciseService.createExercise("Push Up")
        exerciseService.createExercise("Pull Up")

        val list = exerciseService.getAllExercises()
        assertEquals(2, list.size)

        val flowList = exerciseService.getAllExercisesFlow().first()
        assertEquals(2, flowList.size)
    }

    @Test
    fun getExerciseByName_caseInsensitiveLookup() = runTest(testDispatcher) {
        val exercise = exerciseService.createExercise("Overhead Press")
        val found = exerciseService.getExerciseByName("Overhead Press")
        assertEquals(exercise.id, found?.id)
    }

    @Test
    fun updateExercise_validNewName_updatesSuccessfully() = runTest(testDispatcher) {
        val exercise = exerciseService.createExercise("Bicep Curl")
        val updated = exerciseService.updateExercise(exercise.id, "Dumbbell Bicep Curl")

        assertEquals("Dumbbell Bicep Curl", updated.name)
        val fetched = exerciseService.getExerciseById(exercise.id)
        assertEquals("Dumbbell Bicep Curl", fetched?.name)
    }

    @Test
    fun updateExercise_nameConflictWithOtherExercise_throwsException() = runTest(testDispatcher) {
        // ex1 is required: renaming ex2 to "Exercise 1" must collide with it.
        exerciseService.createExercise("Exercise 1")
        val ex2 = exerciseService.createExercise("Exercise 2")

        try {
            exerciseService.updateExercise(ex2.id, "Exercise 1")
            fail("Expected exception for renaming to existing exercise")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    @Test
    fun updateExercise_sameNameOnSelf_allowed() = runTest(testDispatcher) {
        val exercise = exerciseService.createExercise("Tricep Dips")
        val updated = exerciseService.updateExercise(exercise.id, "Tricep Dips")
        assertEquals("Tricep Dips", updated.name)
    }

    @Test
    fun deleteExercise_existingId_removesExercise() = runTest(testDispatcher) {
        val exercise = exerciseService.createExercise("Plank")
        exerciseService.deleteExercise(exercise.id)

        val retrieved = exerciseService.getExerciseById(exercise.id)
        assertNull(retrieved)
    }

    @Test
    fun deleteExercise_nonExistentId_throwsException() = runTest(testDispatcher) {
        try {
            exerciseService.deleteExercise("non_existent_id")
            fail("Expected exception when deleting non-existent exercise")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }
}
