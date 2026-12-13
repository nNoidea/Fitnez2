package com.nnoidea.fitnez2.service

import android.content.Context
import androidx.paging.asItemSnapshotListFlow
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.runDeterministic
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Record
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

// Compare displayed pages against an independent, complete database query in small test fixtures.
internal suspend fun RecordService.getLatestRecords(limit: Int = 100) =
    getRecordsByDateRange(Long.MIN_VALUE, Long.MAX_VALUE).take(limit)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RecordServiceTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var database: AppDatabase
    private lateinit var exerciseService: ExerciseService
    private lateinit var recordService: RecordService
    private lateinit var testExerciseId: String

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = createTestDatabase(context, testDispatcher)
        exerciseService = ExerciseService(database)
        recordService = RecordService(database)

        testExerciseId = runDeterministic(testDispatcher) {
            exerciseService.createExercise("Squat").id
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createRecord_validParams_createsAndIncrementsOrderNumber() = runTest(testDispatcher) {
        val now = 1000000L
        val r1 = recordService.createRecord(testExerciseId, sets = 3, reps = 10, weight = 100.0, date = now)
        assertEquals(0, r1.orderNumber)

        val r2 = recordService.createRecord(testExerciseId, sets = 3, reps = 8, weight = 105.0, date = now)
        assertEquals(1, r2.orderNumber)

        val retrieved = recordService.getRecordById(r1.id)
        assertNotNull(retrieved)
        assertEquals(100.0, retrieved!!.weight, 0.001)
    }

    @Test
    fun createRecord_invalidValues_throwsIllegalArgumentException() = runTest(testDispatcher) {
        try {
            recordService.createRecord(testExerciseId, sets = 0, reps = 10, weight = 50.0, date = System.currentTimeMillis())
            fail("Expected exception for sets = 0")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }

        try {
            recordService.createRecord(testExerciseId, sets = 3, reps = -1, weight = 50.0, date = System.currentTimeMillis())
            fail("Expected exception for negative reps")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    @Test
    fun getRecordsByExerciseId_andFlow_returnsFilteredRecords() = runTest(testDispatcher) {
        val ex2 = exerciseService.createExercise("Bench Press")
        val now = System.currentTimeMillis()

        recordService.createRecord(testExerciseId, 3, 10, 100.0, now)
        recordService.createRecord(ex2.id, 4, 8, 80.0, now)

        val squatRecords = recordService.getRecordsByExerciseId(testExerciseId)
        assertEquals(1, squatRecords.size)
        assertEquals(testExerciseId, squatRecords[0].exerciseId)

        val flowRecords = recordService.getRecordsByExerciseIdFlow(testExerciseId).first()
        assertEquals(1, flowRecords.size)

        val multiRecords = recordService.history(listOf(testExerciseId, ex2.id)).asItemSnapshotListFlow().first().items
        assertEquals(2, multiRecords.size)
    }

    @Test
    fun getLatestRecord_returnsRecordWithExerciseModel() = runTest(testDispatcher) {
        val now = System.currentTimeMillis()
        recordService.createRecord(testExerciseId, 3, 10, 100.0, now)

        val latest = recordService.getLatestRecord()
        assertNotNull(latest)
        assertEquals("Squat", latest?.exerciseName)
        assertEquals(100.0, latest?.record?.weight ?: 0.0, 0.001)

        val latestByExercise = recordService.getLatestRecordByExerciseId(testExerciseId)
        assertEquals("Squat", latestByExercise?.exerciseName)
    }

    @Test
    fun totalRecordCount_countsAllExercises() = runTest(testDispatcher) {
        val ex2 = exerciseService.createExercise("Deadlift")
        val now = System.currentTimeMillis()

        recordService.createRecord(testExerciseId, 3, 10, 100.0, now)
        recordService.createRecord(testExerciseId, 3, 10, 100.0, now + 100)
        recordService.createRecord(ex2.id, 1, 5, 140.0, now + 200)

        assertEquals(3, recordService.getTotalRecordCount())
    }

    @Test
    fun dateRangeQueries_getRecordsByDateRangeFlow() = runTest(testDispatcher) {
        val t1 = 10000L
        val t2 = 20000L
        val t3 = 30000L

        recordService.createRecord(testExerciseId, 3, 10, 60.0, t1)
        recordService.createRecord(testExerciseId, 3, 10, 70.0, t2)
        recordService.createRecord(testExerciseId, 3, 10, 80.0, t3)

        val rangeList = recordService.getRecordsByDateRangeFlow(15000L, 35000L).first()
        assertEquals(2, rangeList.size)
    }

    @Test
    fun updateRecord_modifiesExistingRecord() = runTest(testDispatcher) {
        val rec = recordService.createRecord(testExerciseId, 3, 10, 100.0, System.currentTimeMillis())
        val updated = recordService.updateRecord(rec.id, sets = 4, reps = 12, weight = 105.0)

        assertEquals(4, updated.sets)
        assertEquals(12, updated.reps)
        assertEquals(105.0, updated.weight, 0.001)

        val retrieved = recordService.getRecordById(rec.id)
        assertEquals(4, retrieved?.sets)
    }

    @Test
    fun updateRecord_nonExistent_throwsException() = runTest(testDispatcher) {
        try {
            recordService.updateRecord("missing_id", 3, 10, 50.0)
            fail("Expected exception for updating non-existent record")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
    }

    @Test
    fun deleteAndRestoreRecord_restoresExactRecordData() = runTest(testDispatcher) {
        val rec = recordService.createRecord(testExerciseId, 3, 10, 100.0, 50000L)
        val snapshot = recordService.getRecordById(rec.id)!!

        recordService.deleteRecords(setOf(rec.id))
        assertNull(recordService.getRecordById(rec.id))
        assertEquals(0, recordService.getTotalRecordCount())

        recordService.restoreRecords(listOf(snapshot))
        val restored = recordService.getRecordById(rec.id)
        assertNotNull(restored)
        assertEquals(rec.id, restored?.id)
        assertEquals(rec.orderNumber, restored?.orderNumber)
        assertEquals(100.0, restored?.weight ?: 0.0, 0.001)
    }

    @Test
    fun deleteRecords_missingId_rollsBackTheWholeGroup() = runTest(testDispatcher) {
        val existing = recordService.createRecord(testExerciseId, 2, 8, 40.0, 1000L)
        try {
            recordService.deleteRecords(linkedSetOf(existing.id, "invalid_id"))
            fail("Expected exception for deleting non-existent record")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
        assertEquals(existing, recordService.getRecordById(existing.id))
    }

    @Test
    fun history_ordersTiedDatesByOrderNumberThenId() = runTest(testDispatcher) {
        val records = List(3) { recordService.createRecord(testExerciseId, 1, 5, 50.0, 1000L) }
        val tied = records.mapIndexed { i, record -> record.copy(orderNumber = i / 2) }
        recordService.updateRecordDates(tied)
        val rows = recordService.history().asItemSnapshotListFlow().first().items
        val newestFirst = compareByDescending<Record> { it.orderNumber }.thenByDescending { it.id }
        assertEquals(tied.sortedWith(newestFirst), rows)
    }

    @Test
    fun updateRecordDates_updatesAtomicallyAndPreservesMetrics() = runTest(testDispatcher) {
        val r1 = recordService.createRecord(testExerciseId, sets = 4, reps = 8, weight = 90.0, date = 10_000L)
        val r2 = recordService.createRecord(testExerciseId, sets = 3, reps = 12, weight = 75.0, date = 20_000L)

        val persisted = recordService.updateRecordDates(
            listOf(
                r1.copy(date = 50_000L, orderNumber = 0),
                r2.copy(date = 40_000L, orderNumber = 0)
            )
        )
        assertEquals(2, persisted.size)
        val loaded1 = recordService.getRecordById(r1.id)!!
        val loaded2 = recordService.getRecordById(r2.id)!!
        assertEquals(50_000L, loaded1.date)
        assertEquals(90.0, loaded1.weight, 0.001)
        assertEquals(40_000L, loaded2.date)
        assertEquals(75.0, loaded2.weight, 0.001)

        val inRange = recordService.getRecordsByDateRange(35_000L, 55_000L)
        assertEquals(listOf(r1.id, r2.id), inRange.map { it.id })
    }

    @Test
    fun updateRecordDates_missingId_rollsBackTransaction() = runTest(testDispatcher) {
        val r1 = recordService.createRecord(testExerciseId, sets = 3, reps = 10, weight = 100.0, date = 10_000L)
        try {
            recordService.updateRecordDates(
                listOf(
                    r1.copy(date = 99_000L),
                    r1.copy(id = "missing_id", date = 98_000L)
                )
            )
            fail("Expected exception for missing record id")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
        assertEquals(10_000L, recordService.getRecordById(r1.id)?.date)
    }

    @Test
    fun createRecords_insertsBatchAtomicallyAndValidatesBeforeWriting() = runTest(testDispatcher) {
        assertTrue(recordService.createRecords(emptyList()).isEmpty())

        val created = recordService.createRecords(
            listOf(
                RecordService.NewRecordRequest(testExerciseId, sets = 3, reps = 10, weight = 80.0, date = 1_000L),
                RecordService.NewRecordRequest(testExerciseId, sets = 4, reps = 8, weight = 85.0, date = 1_000L)
            )
        )
        assertEquals(2, created.size)
        assertEquals(listOf(0, 1), created.map { it.orderNumber })
        assertEquals(2, recordService.getTotalRecordCount())

        try {
            recordService.createRecords(
                listOf(
                    RecordService.NewRecordRequest(testExerciseId, sets = 3, reps = 10, weight = 90.0, date = 2_000L),
                    RecordService.NewRecordRequest(testExerciseId, sets = 0, reps = 10, weight = 90.0, date = 2_001L)
                )
            )
            fail("Expected validation failure for zero sets")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.isNotEmpty())
        }
        assertEquals(2, recordService.getTotalRecordCount())
    }
}
