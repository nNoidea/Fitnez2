package com.nnoidea.fitnez2.service

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.data.AppDatabase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupServiceTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var backupService: BackupService
    private lateinit var exerciseService: ExerciseService
    private lateinit var recordService: RecordService
    private lateinit var workoutService: WorkoutService

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        context = ApplicationProvider.getApplicationContext()
        database = createTestDatabase(context, testDispatcher)
        backupService = BackupService(context, database, ioDispatcher = testDispatcher)
        exerciseService = ExerciseService(database)
        recordService = RecordService(database)
        workoutService = WorkoutService(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun exportAndImport_roundTripRestoresAllData() {
        runTest(testDispatcher) {
            // 1. Seed data
            val squat = exerciseService.createExercise("Squat")
            val bench = exerciseService.createExercise("Bench Press")
            recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 100.0, date = 1000L)
            recordService.createRecord(bench.id, sets = 4, reps = 8, weight = 80.0, date = 2000L)

            val workout = workoutService.createWorkout("Strength Day")
            workoutService.addRecordToWorkout(workout.id, squat.id, sets = 3, reps = 10, weight = 100.0)

            // 2. Export to temporary file
            val tempFile = File(context.cacheDir, "test_backup.json")
            val uri = Uri.fromFile(tempFile)

            val exportResult = backupService.exportData(uri)
            assertTrue("Export should succeed", exportResult.isSuccess)
            assertTrue("Backup file must exist", tempFile.exists())
            assertTrue("Backup file must not be empty", tempFile.length() > 0)

            // 3. Clear database
            database.recordDao().deleteAllRecords()
            database.exerciseDao().deleteAllExercises()
            database.workoutDao().deleteAllWorkouts()

            assertEquals(0, exerciseService.getAllExercises().size)
            assertEquals(0, recordService.getTotalRecordCount())
            assertEquals(0, workoutService.getAllWorkouts().size)

            // 4. Import from file
            val importResult = backupService.importData(uri)
            assertTrue("Import should succeed", importResult.isSuccess)

            // 5. Verify restoration
            val restoredExercises = exerciseService.getAllExercises()
            assertEquals(2, restoredExercises.size)
            assertTrue(restoredExercises.any { it.name == "Squat" })
            assertTrue(restoredExercises.any { it.name == "Bench Press" })

            assertEquals(2, recordService.getTotalRecordCount())
            val restoredWorkouts = workoutService.getAllWorkouts()
            assertEquals(1, restoredWorkouts.size)
            assertEquals("Strength Day", restoredWorkouts[0].name)

            tempFile.delete()
        }
    }

    @Test
    fun importData_invalidJson_returnsFailure() {
        runTest(testDispatcher) {
            val corruptedFile = File(context.cacheDir, "corrupted.json")
            corruptedFile.writeText("INVALID NOT JSON DATA")
            val uri = Uri.fromFile(corruptedFile)

            val result = backupService.importData(uri)
            assertTrue("Import on invalid data should fail", result.isFailure)

            corruptedFile.delete()
        }
    }

    @Test
    fun importData_legacyMinifiedFormat_importsSuccessfully() {
        runTest(testDispatcher) {
            // Legacy JSON format structure: {"a":[{"a":"Deadlift","b":[{"a":3,"b":5,"c":120.0,"d":5000}]}]}
            val legacyJson = """
                {
                    "a": [
                        {
                            "a": "Deadlift",
                            "b": [
                                {"a": 3, "b": 5, "c": 120.0, "d": 5000}
                            ]
                        }
                    ]
                }
            """.trimIndent()

            val legacyFile = File(context.cacheDir, "legacy.json")
            legacyFile.writeText(legacyJson)
            val uri = Uri.fromFile(legacyFile)

            val result = backupService.importData(uri)
            assertTrue("Legacy import should succeed", result.isSuccess)

            val exercises = exerciseService.getAllExercises()
            assertEquals(1, exercises.size)
            assertEquals("Deadlift", exercises[0].name)
            assertEquals(1, recordService.getTotalRecordCount())

            legacyFile.delete()
        }
    }

    @Test
    fun exportData_overwriteWithSmallerDataset_truncatesCleanlyAndImports() {
        runTest(testDispatcher) {
            val squat = exerciseService.createExercise("Squat")
            val r1 = recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 100.0, date = 1000L)
            val r2 = recordService.createRecord(squat.id, sets = 4, reps = 8, weight = 110.0, date = 2000L)
            val r3 = recordService.createRecord(squat.id, sets = 5, reps = 5, weight = 120.0, date = 3000L)

            val tempFile = File(context.cacheDir, "overwrite_truncation_backup.json")
            val uri = Uri.fromFile(tempFile)
            try {
                assertTrue(backupService.exportData(uri).isSuccess)
                val initialLength = tempFile.length()

                recordService.deleteRecords(setOf(r2.id))
                recordService.deleteRecords(setOf(r3.id))
                assertTrue(backupService.exportData(uri).isSuccess)
                assertTrue(
                    "Shrunk backup file should be smaller than initial file",
                    tempFile.length() < initialLength
                )

                database.recordDao().deleteAllRecords()
                database.exerciseDao().deleteAllExercises()
                assertTrue(backupService.importData(uri).isSuccess)
                assertEquals(1, recordService.getTotalRecordCount())
                assertEquals(r1.weight, recordService.getLatestRecords().first().weight, 0.01)
            } finally {
                tempFile.delete()
            }
        }
    }

    @Test
    fun exportToDocumentsFolder_createsThenReusesAndroidDeduplicatedEntryInPlace() {
        runTest(testDispatcher) {
            val providerDir = File(context.cacheDir, "fake_mediastore_${System.nanoTime()}").apply { mkdirs() }
            val fakeProvider = FakeMediaStoreProvider(providerDir).apply {
                attachInfo(context, ProviderInfo().apply { authority = MediaStore.AUTHORITY })
            }
            ShadowContentResolver.registerProviderInternal(MediaStore.AUTHORITY, fakeProvider)
            try {
                val squat = exerciseService.createExercise("Squat")
                recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 100.0, date = 1000L)

                val fileName = "2026-12-07-fitnez2-0.5.0-auto.json"
                // First export simulates Android Scoped Storage renaming to " (1).json" due to pre-uninstall collision
                val firstResult = backupService.exportToDocumentsFolder("Documents/Fitnez2", fileName)
                assertTrue("First export failed: ${firstResult.exceptionOrNull()}", firstResult.isSuccess)
                assertEquals(1, fakeProvider.insertCount)
                assertEquals("2026-12-07-fitnez2-0.5.0-auto (1).json", fakeProvider.entries.single().displayName)

                // Second export must find and update that same " (1).json" entry in place (no (2).json spam)
                recordService.createRecord(squat.id, sets = 4, reps = 8, weight = 110.0, date = 2000L)
                val secondResult = backupService.exportToDocumentsFolder("Documents/Fitnez2", fileName)
                assertTrue("Second export failed: ${secondResult.exceptionOrNull()}", secondResult.isSuccess)
                assertEquals(1, fakeProvider.insertCount)
                assertEquals(1, fakeProvider.entries.size)
                assertTrue(fakeProvider.entries.single().file.readText().contains("110.0"))
            } finally {
                providerDir.deleteRecursively()
            }
        }
    }

    private data class FakeMediaEntry(
        val id: Long,
        val displayName: String,
        val relativePath: String,
        val file: File
    )

    private class FakeMediaStoreProvider(private val rootDir: File) : ContentProvider() {
        val entries = mutableListOf<FakeMediaEntry>()
        var insertCount = 0
        private var nextId = 1L

        override fun onCreate(): Boolean = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?
        ): Cursor {
            val cursor = MatrixCursor(arrayOf(MediaStore.MediaColumns._ID))
            val exactName = selectionArgs?.getOrNull(0)
            val likePrefix = selectionArgs?.getOrNull(1)?.substringBefore("%")
            val relPathSlash = selectionArgs?.getOrNull(2)
            entries.reversed().forEach { entry ->
                val pathMatches = entry.relativePath == relPathSlash
                val nameMatches = entry.displayName == exactName ||
                    (likePrefix != null && entry.displayName.startsWith(likePrefix) && entry.displayName.endsWith(".json"))
                if (pathMatches && nameMatches) {
                    cursor.addRow(arrayOf(entry.id))
                }
            }
            return cursor
        }

        override fun insert(uri: Uri, values: ContentValues?): Uri {
            insertCount++
            val requested = values?.getAsString(MediaStore.MediaColumns.DISPLAY_NAME) ?: "backup.json"
            val dedupedName = requested.removeSuffix(".json") + " ($insertCount).json"
            val relPath = values?.getAsString(MediaStore.MediaColumns.RELATIVE_PATH) ?: ""
            val id = nextId++
            val file = File(rootDir, dedupedName).apply { createNewFile() }
            entries.add(FakeMediaEntry(id, dedupedName, relPath, file))
            return ContentUris.withAppendedId(uri, id)
        }

        override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
            val pfd = openFile(uri, mode)
            return AssetFileDescriptor(pfd, 0, AssetFileDescriptor.UNKNOWN_LENGTH)
        }

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
            val id = ContentUris.parseId(uri)
            val entry = entries.first { it.id == id }
            return ParcelFileDescriptor.open(
                entry.file,
                ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_TRUNCATE
            )
        }

        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 1

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 1

        override fun getType(uri: Uri): String = "application/json"
    }
}
