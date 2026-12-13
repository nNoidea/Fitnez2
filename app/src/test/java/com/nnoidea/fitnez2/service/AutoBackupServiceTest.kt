package com.nnoidea.fitnez2.service

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.InMemoryPreferencesDataStore
import com.nnoidea.fitnez2.createTestDatabase
import com.nnoidea.fitnez2.createTestSettingsService
import com.nnoidea.fitnez2.data.AppDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AutoBackupServiceTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var context: Context
    private lateinit var dataStore: InMemoryPreferencesDataStore
    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var backupService: BackupService
    private lateinit var exerciseService: ExerciseService
    private lateinit var recordService: RecordService
    private lateinit var backupDir: File

    private var documentsExportCalls = 0
    private var treeExportCalls = 0

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        context = ApplicationProvider.getApplicationContext()
        dataStore = InMemoryPreferencesDataStore()
        database = createTestDatabase(context, testDispatcher)
        settingsService = createTestSettingsService(dataStore)
        backupService = BackupService(context, database, ioDispatcher = testDispatcher)
        exerciseService = ExerciseService(database)
        recordService = RecordService(database)
        backupDir = File(context.cacheDir, "auto_backup_test_${System.nanoTime()}").apply { mkdirs() }
        documentsExportCalls = 0
        treeExportCalls = 0
    }

    @After
    fun tearDown() {
        database.close()
        backupDir.deleteRecursively()
    }

    private fun createService(
        nowProvider: () -> Instant = { Instant.parse("2026-12-06T12:00:00Z") },
        debounceMs: Long = AutoBackupService.DEFAULT_DEBOUNCE_MS,
        failingError: Throwable? = null
    ): AutoBackupService {
        return AutoBackupService(
            context = context,
            database = database,
            settingsService = settingsService,
            backupService = backupService,
            versionName = "0.5.0",
            debounceMs = debounceMs,
            nowProvider = nowProvider,
            zoneIdProvider = { ZoneOffset.UTC },
            documentsExporter = { fileName ->
                documentsExportCalls++
                if (failingError != null) {
                    Result.failure(failingError)
                } else {
                    backupService.exportData(Uri.fromFile(File(backupDir, fileName)))
                }
            },
            treeExporter = { _, fileName ->
                treeExportCalls++
                if (failingError != null) {
                    Result.failure(failingError)
                } else {
                    backupService.exportData(Uri.fromFile(File(backupDir, fileName)))
                }
            }
        )
    }

    @Test
    fun dailyAndManualFileNames_formatIsoDateVersionAndSuffix() {
        val date = LocalDate.of(2026, 12, 6)
        assertEquals(
            "2026-12-06-fitnez2-0.5.0-auto.json",
            AutoBackupService.dailyFileName(date = date, versionName = "0.5.0")
        )
        assertEquals(
            "2026-12-06-fitnez2-0.5.0-manual.json",
            AutoBackupService.manualFileName(date = date, versionName = "0.5.0")
        )
    }

    @Test
    fun autoBackup_isEnabledByDefaultInDocumentsFolder_andStaysOffWhenDisabled() = runTest(testDispatcher) {
        assertEquals(
            AutoBackupService.DEFAULT_DOCUMENTS_LOCATION,
            settingsService.autoBackupUriFlow.first()
        )
        val service = createService()
        service.disable()
        assertNull(settingsService.autoBackupUriFlow.first())
    }

    @Test
    fun extractFolderDisplayPath_formatsDefaultAndSafLocations() {
        assertEquals(
            "Documents/Fitnez2/",
            AutoBackupService.extractFolderDisplayPath(AutoBackupService.DEFAULT_DOCUMENTS_LOCATION)
        )
        assertEquals(
            "Documents/Fitnez2/",
            AutoBackupService.extractFolderDisplayPath(
                "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FFitnez2"
            )
        )
        assertEquals(
            "Backups/",
            AutoBackupService.extractFolderDisplayPath(
                "content://com.android.externalstorage.documents/tree/primary%3ABackups/"
            )
        )
        assertEquals(
            "My Folder/",
            AutoBackupService.extractFolderDisplayPath(
                "content://com.example/tree/1234-5678%3AMy%20Folder"
            )
        )
        assertEquals(
            "Backup/",
            AutoBackupService.extractFolderDisplayPath(
                "content://com.android.externalstorage.documents/tree/primary%3A"
            )
        )
    }

    @Test
    fun enableDefault_persistsDefaultLocationRunsInitialBackupAndRecordsTimestamp() = runTest(testDispatcher) {
        exerciseService.createExercise("Squat")
        val service = createService()

        val result = service.enableDefault()

        assertTrue(result.isSuccess)
        assertEquals(1, documentsExportCalls)
        assertEquals(0, treeExportCalls)
        assertEquals(AutoBackupService.DEFAULT_DOCUMENTS_LOCATION, settingsService.autoBackupUriFlow.first())
        assertEquals(
            Instant.parse("2026-12-06T12:00:00Z").toEpochMilli(),
            settingsService.autoBackupLastTimeFlow.first()
        )
        assertNull(settingsService.autoBackupLastErrorFlow.first())
        assertTrue(File(backupDir, "2026-12-06-fitnez2-0.5.0-auto.json").exists())
    }

    @Test
    fun switchFromDefaultToCustomSafFolder_usesTreeExporterAndUpdatesLocation() = runTest(testDispatcher) {
        exerciseService.createExercise("Bench Press")
        val service = createService()

        assertTrue(service.enableDefault().isSuccess)
        assertEquals(1, documentsExportCalls)
        assertEquals(0, treeExportCalls)

        val customTreeUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ACustomBackups")
        assertTrue(service.enable(customTreeUri).isSuccess)
        assertEquals(1, documentsExportCalls)
        assertEquals(1, treeExportCalls)
        assertEquals(customTreeUri.toString(), settingsService.autoBackupUriFlow.first())
    }

    @Test
    fun enable_persistsUriRunsInitialBackupAndRecordsTimestamp() = runTest(testDispatcher) {
        exerciseService.createExercise("Squat")
        val service = createService()
        val fakeTreeUri = Uri.parse("content://com.example/tree/primary%3ABackups")

        val result = service.enable(fakeTreeUri)

        assertTrue(result.isSuccess)
        assertEquals(fakeTreeUri.toString(), settingsService.autoBackupUriFlow.first())
        assertEquals(
            Instant.parse("2026-12-06T12:00:00Z").toEpochMilli(),
            settingsService.autoBackupLastTimeFlow.first()
        )
        assertNull(settingsService.autoBackupLastErrorFlow.first())
        assertTrue(File(backupDir, "2026-12-06-fitnez2-0.5.0-auto.json").exists())
    }

    @Test
    fun databaseChanges_debounceAndOverwriteTodaysJsonCleanly() = runTest(testDispatcher) {
        val service = createService(debounceMs = 1_000L)
        service.enable(Uri.parse("content://com.example/tree/primary%3ABackups"))

        backgroundScope.launch { service.observeDatabaseChanges() }
        runCurrent()

        val squat = exerciseService.createExercise("Squat")
        recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 100.0, date = 1000L)
        val r2 = recordService.createRecord(squat.id, sets = 4, reps = 8, weight = 110.0, date = 2000L)
        runCurrent()

        val dailyFile = File(backupDir, "2026-12-06-fitnez2-0.5.0-auto.json")
        // Before debounce expires, no debounced write has occurred yet (only initial enable() export).
        assertEquals(1, treeExportCalls)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(2, treeExportCalls)
        assertTrue(dailyFile.readText().contains("110.0"))
        val sizeWithTwoRecords = dailyFile.length()

        // Shrink DB: overwrite same daily file cleanly without corrupt trailing bytes.
        recordService.deleteRecords(setOf(r2.id))
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()
        assertTrue(dailyFile.length() < sizeWithTwoRecords)

        // Re-import the overwritten file to prove it is valid JSON with 1 record.
        database.recordDao().deleteAllRecords()
        database.exerciseDao().deleteAllExercises()
        assertTrue(backupService.importData(Uri.fromFile(dailyFile)).isSuccess)
        assertEquals(1, recordService.getTotalRecordCount())
        assertEquals(100.0, recordService.getLatestRecords().first().weight, 0.01)
    }

    @Test
    fun nextDayChange_createsNewDailyFileAndPreservesPreviousDay() = runTest(testDispatcher) {
        var currentNow = Instant.parse("2026-12-06T22:00:00Z")
        val service = createService(nowProvider = { currentNow }, debounceMs = 1_000L)
        service.enable(Uri.parse("content://com.example/tree/primary%3ABackups"))

        backgroundScope.launch { service.observeDatabaseChanges() }
        runCurrent()

        val squat = exerciseService.createExercise("Squat")
        recordService.createRecord(squat.id, sets = 3, reps = 5, weight = 100.0, date = 1000L)
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()

        val dayOneFile = File(backupDir, "2026-12-06-fitnez2-0.5.0-auto.json")
        assertTrue(dayOneFile.readText().contains("Squat"))

        // Cross midnight into next day and log another set.
        currentNow = Instant.parse("2026-12-07T08:00:00Z")
        recordService.createRecord(squat.id, sets = 3, reps = 5, weight = 105.0, date = 2000L)
        runCurrent()
        advanceTimeBy(1_000L)
        runCurrent()

        val dayTwoFile = File(backupDir, "2026-12-07-fitnez2-0.5.0-auto.json")
        assertTrue("Previous day backup must be kept", dayOneFile.exists())
        assertTrue("New day backup must contain new record", dayTwoFile.readText().contains("105.0"))
    }

    @Test
    fun disable_clearsStateAndStopsWritingOnDbChanges() = runTest(testDispatcher) {
        val service = createService(debounceMs = 1_000L)
        service.enable(Uri.parse("content://com.example/tree/primary%3ABackups"))
        val dailyFile = File(backupDir, "2026-12-06-fitnez2-0.5.0-auto.json")
        assertTrue(dailyFile.delete())

        service.disable()

        assertNull(settingsService.autoBackupUriFlow.first())
        assertNull(settingsService.autoBackupLastTimeFlow.first())
        assertNull(settingsService.autoBackupLastErrorFlow.first())

        backgroundScope.launch { service.observeDatabaseChanges() }
        runCurrent()
        exerciseService.createExercise("Deadlift")
        runCurrent()
        advanceTimeBy(2_000L)
        runCurrent()
        assertTrue("Disabled auto-backup must not write files", !dailyFile.exists())
    }

    @Test
    fun exportFailure_recordsLastErrorWithoutThrowing() = runTest(testDispatcher) {
        val service = createService(failingError = IOException("Folder removed"))
        val result = service.enable(Uri.parse("content://com.example/tree/primary%3AMissing"))

        assertTrue(result.isFailure)
        assertEquals("Folder removed", settingsService.autoBackupLastErrorFlow.first())
    }
}
