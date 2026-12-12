package com.nnoidea.fitnez2.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.prepareRecordDisplayItems
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseSeederTest {

    @Test
    fun firstStartSeed_staysSmallRecentAndProgressing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val seeded = CompletableDeferred<Unit>()
        var dbRef: AppDatabase? = null
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(DatabaseSeeder(this, { dbRef!! }) { seeded.complete(Unit) })
            .build()
        dbRef = db
        // First access triggers onCreate; the seeder populates asynchronously.
        db.exerciseDao().getAllExercises()
        withTimeout(10_000) { seeded.await() }
        val exercises = db.exerciseDao().getAllExercises()
        assertEquals(7, exercises.size)
        val names = exercises.map { it.name }
        assertTrue(names.contains("Squat"))
        assertTrue(names.contains("Bench Press"))

        val squatRecords = db.recordDao()
            .getRecordsByExerciseId(exercises.first { it.name == "Squat" }.id, limit = 100)
            .sortedBy { it.date }
        val records = db.recordDao().getAllRecordsOrdered().asReversed()
        val latest = db.recordDao().getLatestRecord()
        db.close()

        // A handful of back-to-back Squat sessions, strictly increasing.
        assertEquals(5, squatRecords.size)
        assertEquals(5, squatRecords.map { TimeUtils.getWorkoutLocalDate(it.date, 0) }.toSet().size)
        val squatWeights = squatRecords.map { it.weight }
        assertEquals(squatWeights.sorted(), squatWeights)
        assertTrue(squatWeights.last() > squatWeights.first())

        val groups = prepareRecordDisplayItems(records, exercises.associate { it.id to it.name }, useAlternatingColors = true)
            .filterIsInstance<RecordDisplayItem.RecordGroup>()
        val presses = groups.filter { it.records.first().exerciseName.endsWith(" Press") }
        presses.forEach { group ->
            assertEquals(3, group.records.size)
            assertTrue(group.records.all { it.record.sets == 1 && it.record.reps == 8 })
        }
        assertEquals(listOf("Squat", "Overhead Press", "Bench Press"), groups.take(3).map { it.records.first().exerciseName })
        assertEquals(listOf(30.0, 42.5, 40.0), presses.map { it.records.map { row -> row.record.weight }.distinct().single() })

        assertEquals(10, groups.size)
        assertTrue(records.all { it.date > System.currentTimeMillis() - 7 * 86400000L })

        // Today's Squat is the latest record so the graph opens on it.
        assertEquals("Squat", latest?.exerciseName)
    }
}
