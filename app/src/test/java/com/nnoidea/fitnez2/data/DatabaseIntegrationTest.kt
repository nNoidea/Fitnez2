package com.nnoidea.fitnez2.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.localization.LocalizationManager
import com.nnoidea.fitnez2.data.dao.ExerciseDao
import com.nnoidea.fitnez2.data.dao.RecordDao
import com.nnoidea.fitnez2.data.dao.WorkoutDao
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.data.entities.WorkoutRecord
import com.nnoidea.fitnez2.service.ExerciseService
import kotlinx.coroutines.runBlocking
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
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseIntegrationTest {
    private lateinit var db: AppDatabase
    private lateinit var exerciseDao: ExerciseDao
    private lateinit var recordDao: RecordDao
    private lateinit var workoutDao: WorkoutDao
    private lateinit var exerciseService: ExerciseService

    @Before
    fun createDb() {
        LocalizationManager.setLanguage(null)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        exerciseDao = db.exerciseDao()
        recordDao = db.recordDao()
        workoutDao = db.workoutDao()
        exerciseService = ExerciseService(db)
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
        LocalizationManager.setLanguage(null)
    }

    @Test
    fun exerciseDao_insertAndQueryByIdAndName() = runBlocking {
        val exercise = Exercise(name = "Bench Press")
        exerciseDao.insertExercise(exercise)

        val retrievedById = exerciseDao.getExerciseById(exercise.id)
        assertNotNull(retrievedById)
        assertEquals("Bench Press", retrievedById?.name)

        // Case-insensitive query
        val retrievedByNameLower = exerciseDao.getExerciseByName("bench press")
        assertNotNull(retrievedByNameLower)
        assertEquals(exercise.id, retrievedByNameLower?.id)

        val retrievedByNameUpper = exerciseDao.getExerciseByName("BENCH PRESS")
        assertNotNull(retrievedByNameUpper)
        assertEquals(exercise.id, retrievedByNameUpper?.id)
    }

    @Test
    fun exerciseDao_getAllExercisesOrderedAlphabetically() = runBlocking {
        exerciseDao.insertExercise(Exercise(name = "Squat"))
        exerciseDao.insertExercise(Exercise(name = "Bench Press"))
        exerciseDao.insertExercise(Exercise(name = "Deadlift"))

        val list = exerciseDao.getAllExercises()
        assertEquals(3, list.size)
        assertEquals("Bench Press", list[0].name)
        assertEquals("Deadlift", list[1].name)
        assertEquals("Squat", list[2].name)
    }

    @Test
    fun exerciseDao_updateExercise() = runBlocking {
        val exercise = Exercise(name = "Push Up")
        exerciseDao.insertExercise(exercise)

        val modified = exercise.copy(name = "Weighted Push Up")
        exerciseDao.updateExercise(modified)

        val retrieved = exerciseDao.getExerciseById(exercise.id)
        assertEquals("Weighted Push Up", retrieved?.name)
    }

    @Test
    fun exerciseDao_deleteExercise() = runBlocking {
        val exercise = Exercise(name = "Pull Up")
        exerciseDao.insertExercise(exercise)

        exerciseDao.deleteExercise(exercise)
        assertNull(exerciseDao.getExerciseById(exercise.id))
    }

    @Test
    fun recordSortingAndCascadeDeletion() = runBlocking {
        exerciseDao.insertExercise(Exercise(name = "Squat"))
        val exerciseId = exerciseDao.getAllExercises()[0].id

        val now = 10000L
        recordDao.insertRecord(Record(exerciseId = exerciseId, sets = 1, reps = 5, weight = 10.0, date = now - 1000L, orderNumber = 0))
        recordDao.insertRecord(Record(exerciseId = exerciseId, sets = 1, reps = 5, weight = 20.0, date = now, orderNumber = 0))
        recordDao.insertRecord(Record(exerciseId = exerciseId, sets = 1, reps = 5, weight = 30.0, date = now, orderNumber = 0))

        val allRecords = recordDao.getAllRecordsOrdered()
        assertEquals(3, allRecords.size)

        exerciseDao.deleteExercise(exerciseDao.getExerciseById(exerciseId)!!)
        assertEquals(0, exerciseDao.getAllExercises().size)
        assertEquals(0, recordDao.getAllRecordsOrdered().size)
    }

    @Test
    fun workoutAndWorkoutRecordOperations() = runBlocking {
        exerciseDao.insertExercise(Exercise(name = "Squat"))
        val exId = exerciseDao.getAllExercises()[0].id

        val workout = Workout(name = "Leg Routine")
        workoutDao.insertWorkout(workout)
        assertNotNull(workoutDao.getWorkoutById(workout.id))

        val wr1 = WorkoutRecord(workoutId = workout.id, exerciseId = exId, sets = 3, reps = 10, weight = 100.0)
        val wr2 = WorkoutRecord(workoutId = workout.id, exerciseId = exId, sets = 3, reps = 8, weight = 110.0)
        workoutDao.insertWorkoutRecord(wr1)
        workoutDao.insertWorkoutRecord(wr2)

        val workoutRecords = workoutDao.getRecordsForWorkout(workout.id)
        assertEquals(2, workoutRecords.size)

        workoutDao.deleteRecordsByWorkoutId(workout.id)
        assertEquals(0, workoutDao.getRecordsForWorkout(workout.id).size)

        workoutDao.deleteWorkout(workout)
        assertNull(workoutDao.getWorkoutById(workout.id))
    }

    @Test
    fun exerciseCannotHaveDuplicateName() = runBlocking {
        val baseName = "Bench Press"
        exerciseService.createExercise(baseName)

        try {
            exerciseService.createExercise(baseName)
            fail("Should have thrown exception for exact duplicate name")
        } catch (e: IllegalArgumentException) {
            assertEquals(LocalizationManager.strings.errorExerciseAlreadyExists(baseName), e.message)
        }

        val variants = listOf(
            "bench press", "BENCH PRESS", "BeNcH PrEsS",
            " $baseName", "$baseName ", "  $baseName  "
        )
        for (variant in variants) {
            try {
                exerciseService.createExercise(variant)
                fail("Should have thrown exception for duplicate variant: '$variant'")
            } catch (e: IllegalArgumentException) {
                assertTrue("Expected duplicate error for '$variant'", e.message!!.contains("already exists"))
            }
        }
    }

    @Test
    fun exerciseNameIsTrimmedWhenSaved() = runBlocking {
        exerciseService.createExercise("  Pull Up  ")
        val saved = exerciseDao.getAllExercises().first()
        assertEquals("Pull Up", saved.name)
    }

    @Test
    fun exerciseUpdateAllowsCaseChangeOnSameIdButPreventsDuplicateOnOtherId() = runBlocking {
        val pushUp = exerciseService.createExercise("Push Up")
        exerciseService.updateExercise(pushUp.id, "PUSH UP")
        assertEquals("PUSH UP", exerciseDao.getExerciseById(pushUp.id)!!.name)

        val pullUp = exerciseService.createExercise("Pull Up")
        try {
            exerciseService.updateExercise(pullUp.id, "push up")
            fail("Should have prevented renaming to an existing exercise name (case-insensitive)")
        } catch (e: IllegalArgumentException) {
            assertEquals(LocalizationManager.strings.errorExerciseRenameConflict("push up"), e.message)
        }
    }

    @Test
    fun exerciseCannotHaveEmptyOrBlankName() = runBlocking {
        val blanks = listOf("", " ", "   ")
        for (blank in blanks) {
            try {
                exerciseService.createExercise(blank)
                fail("Should have thrown exception for blank name: '$blank'")
            } catch (e: IllegalArgumentException) {
                assertEquals(LocalizationManager.strings.errorExerciseNameBlank, e.message)
            }
        }
    }

    private suspend fun createExercise(name: String): String {
        exerciseDao.insertExercise(Exercise(name = name))
        return exerciseDao.getAllExercises().first { it.name == name }.id
    }

    private suspend fun addRecord(exerciseId: String, date: Long): Record {
        val record = Record(
            exerciseId = exerciseId,
            sets = 3,
            reps = 10,
            weight = 50.0,
            date = date,
            orderNumber = 0
        )
        recordDao.insertRecord(record)
        return recordDao.getRecordById(record.id)!!
    }

    @Test
    fun creation_insertsRecordsCorrectly() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")

        var t = 1000L
        addRecord(ex1, t++)
        addRecord(ex1, t++)
        addRecord(ex2, t++)
        addRecord(ex2, t++)

        val records = recordDao.getAllRecordsOrdered()
        assertEquals(4, records.size)
        assertEquals(ex1, records[0].exerciseId)
        assertEquals(ex1, records[1].exerciseId)
        assertEquals(ex2, records[2].exerciseId)
        assertEquals(ex2, records[3].exerciseId)
    }

    @Test
    fun deleteSingleRecord_removesCorrectRecord() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")

        var t = 1000L
        val r1 = addRecord(ex1, t++)
        addRecord(ex1, t++)
        addRecord(ex2, t++)

        recordDao.deleteRecord(r1)

        val after = recordDao.getAllRecordsOrdered()
        assertEquals(2, after.size)
        assertEquals(ex1, after[0].exerciseId)
        assertEquals(ex2, after[1].exerciseId)
    }

    @Test
    fun deleteOnlyRecordInGroup_removesIt() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")
        val ex3 = createExercise("Exercise3")

        var t = 1000L
        addRecord(ex1, t++)
        val mid = addRecord(ex2, t++)
        addRecord(ex3, t++)

        recordDao.deleteRecord(mid)

        val after = recordDao.getAllRecordsOrdered()
        assertEquals(2, after.size)
        assertEquals(ex1, after[0].exerciseId)
        assertEquals(ex3, after[1].exerciseId)
    }

    @Test
    fun exerciseDeletion_cascadeDeletesRecords() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")
        val ex3 = createExercise("Exercise3")

        var t = 1000L
        addRecord(ex1, t++)
        addRecord(ex1, t++)
        addRecord(ex2, t++)
        addRecord(ex2, t++)
        addRecord(ex3, t++)
        addRecord(ex3, t++)

        exerciseDao.deleteExercise(exerciseDao.getExerciseById(ex2)!!)

        val after = recordDao.getAllRecordsOrdered()
        assertEquals(4, after.size)
        assertTrue(after.none { it.exerciseId == ex2 })
        assertEquals(2, after.count { it.exerciseId == ex1 })
        assertEquals(2, after.count { it.exerciseId == ex3 })
    }

    @Test
    fun undoDelete_middleRecord_restoresRecords() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")
        val ex3 = createExercise("Exercise3")

        var t = 1000L
        addRecord(ex1, t++)
        val mid = addRecord(ex2, t++)
        addRecord(ex3, t++)

        val savedForUndo = recordDao.getRecordById(mid.id)!!
        recordDao.deleteRecord(mid)
        assertEquals(2, recordDao.getAllRecordsOrdered().size)

        recordDao.insertRecord(savedForUndo)
        val afterUndo = recordDao.getAllRecordsOrdered()
        assertEquals(listOf(ex1, ex2, ex3), afterUndo.map { it.exerciseId })
    }

    @Test
    fun undoDelete_lastRecord_restoresIt() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")

        var t = 1000L
        addRecord(ex1, t++)
        val last = addRecord(ex2, t++)

        val savedForUndo = recordDao.getRecordById(last.id)!!
        recordDao.deleteRecord(last)
        assertEquals(1, recordDao.getAllRecordsOrdered().size)

        recordDao.insertRecord(savedForUndo)
        assertEquals(listOf(ex1, ex2), recordDao.getAllRecordsOrdered().map { it.exerciseId })
    }

    @Test
    fun undoDelete_firstRecord_restoresIt() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")

        var t = 1000L
        val first = addRecord(ex1, t++)
        addRecord(ex2, t++)

        val savedForUndo = recordDao.getRecordById(first.id)!!
        recordDao.deleteRecord(first)
        assertEquals(1, recordDao.getAllRecordsOrdered().size)

        recordDao.insertRecord(savedForUndo)
        assertEquals(listOf(ex1, ex2), recordDao.getAllRecordsOrdered().map { it.exerciseId })
    }

    @Test
    fun undoDelete_onlyRecord_restoresFromEmpty() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val only = addRecord(ex1, 1000L)

        val savedForUndo = recordDao.getRecordById(only.id)!!
        recordDao.deleteRecord(only)
        assertEquals(0, recordDao.getAllRecordsOrdered().size)

        recordDao.insertRecord(savedForUndo)
        assertEquals(listOf(ex1), recordDao.getAllRecordsOrdered().map { it.exerciseId })
    }

    @Test
    fun multipleSequentialDeletes_thenUndo() = runBlocking {
        val ex1 = createExercise("Exercise1")
        val ex2 = createExercise("Exercise2")
        val ex3 = createExercise("Exercise3")

        var t = 1000L
        addRecord(ex1, t++)
        val r2 = addRecord(ex2, t++)
        val r3 = addRecord(ex3, t++)

        recordDao.deleteRecord(r2)
        val savedForUndo = recordDao.getRecordById(r3.id)!!
        recordDao.deleteRecord(r3)
        assertEquals(1, recordDao.getAllRecordsOrdered().size)

        recordDao.insertRecord(savedForUndo)
        assertEquals(listOf(ex1, ex3), recordDao.getAllRecordsOrdered().map { it.exerciseId })
    }
}
