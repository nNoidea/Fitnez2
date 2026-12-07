package com.nnoidea.fitnez2.ui.screens.settings

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.localization.EnglishStrings
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.dataStore
import com.nnoidea.fitnez2.service.AutoBackupService
import com.nnoidea.fitnez2.service.BackupService
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsStateTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var settingsService: SettingsService
    private lateinit var backupService: BackupService
    private lateinit var autoBackupService: AutoBackupService
    private lateinit var scope: CoroutineScope
    private val shownMessages = mutableListOf<String>()
    private var seededSignals = 0
    private var resetTutorialsCalls = 0

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsService = SettingsService(context)
        backupService = BackupService(context, database)
        autoBackupService = AutoBackupService(
            context = context,
            database = database,
            settingsService = settingsService,
            backupService = backupService,
            versionName = "0.5.0",
            documentsExporter = { Result.success(Unit) },
            treeExporter = { _, _ -> Result.success(Unit) }
        )
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        shownMessages.clear()
        seededSignals = 0
        resetTutorialsCalls = 0
    }

    @After
    fun tearDown() {
        scope.cancel()
        database.close()
    }

    private fun createState(): SettingsState {
        return SettingsState(
            settingsService = settingsService,
            backupService = backupService,
            autoBackupService = autoBackupService,
            scope = scope,
            onShowMessage = { shownMessages.add(it) },
            onDatabaseSeeded = { seededSignals++ },
            onResetTutorials = { resetTutorialsCalls++ }
        )
    }

    @Test
    fun generateExportFileName_usesDateVersionManualFormat() {
        val state = createState()
        val fixed = Instant.parse("2026-05-01T14:30:45Z")
        val name = state.generateExportFileName(now = fixed, zoneId = ZoneOffset.UTC, versionName = "0.5.0")
        assertEquals("2026-05-01-fitnez2-0.5.0-manual.json", name)
    }

    @Test
    fun documentPickerContracts_defaultInitialUriToDocumentsFolder() {
        val expectedUri = documentsInitialUri()
        assertEquals(
            "content://com.android.externalstorage.documents/document/primary%3ADocuments",
            expectedUri.toString()
        )

        val createIntent = CreateDocumentInDocumentsFolder("application/json")
            .createIntent(context, "2026-05-01-fitnez2-0.5.0-manual.json")
        assertEquals(
            expectedUri,
            createIntent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri::class.java)
        )

        val openIntent = OpenDocumentInDocumentsFolder()
            .createIntent(context, arrayOf("application/json"))
        assertEquals(
            expectedUri,
            openIntent.getParcelableExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri::class.java)
        )
    }

    @Test
    fun saveDefaults_persistsValuesAndClosesDialog() = runBlocking {
        val state = createState()
        state.showDefaultsDialog = true
        state.saveDefaults(validSets = 4, validReps = 12, validWeight = 55.5)

        withTimeout(3000) {
            while (state.showDefaultsDialog) delay(10)
        }
        assertFalse(state.showDefaultsDialog)
        assertEquals("4", settingsService.defaultSetsFlow.first())
        assertEquals("12", settingsService.defaultRepsFlow.first())
        assertEquals("55.5", settingsService.defaultWeightFlow.first())
    }

    @Test
    fun exportAndImport_emitSnackbarAndDatabaseSeededSignal() = runBlocking {
        val ex = ExerciseService(database).createExercise("Bench Press")
        RecordService(database).createRecord(ex.id, sets = 3, reps = 8, weight = 80.0, date = 1000L)

        val tempFile = File.createTempFile("fitnez2_settings_test", ".json", context.cacheDir)
        try {
            val uri = Uri.fromFile(tempFile)
            val state = createState()

            state.exportData(uri)
            withTimeout(3000) {
                while (state.isExporting || shownMessages.isEmpty()) delay(10)
            }
            assertFalse(state.isExporting)
            assertEquals(listOf(EnglishStrings.labelExportSuccess), shownMessages)

            shownMessages.clear()
            state.requestImport(uri)
            assertTrue(state.showImportConfirmation)
            state.dismissImport()
            assertFalse(state.showImportConfirmation)

            state.requestImport(uri)
            state.confirmImport()
            withTimeout(3000) {
                while (state.isImporting || shownMessages.isEmpty()) delay(10)
            }
            assertFalse(state.isImporting)
            assertEquals(1, seededSignals)
            assertEquals(listOf(EnglishStrings.labelImportSuccess), shownMessages)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun autoBackupSummary_andEnableDefaultChangeFolderDisable_updateStateCorrectly() = runBlocking {
        val state = createState()
        // Enabled by default in Documents/Fitnez2
        assertEquals("Documents/Fitnez2", state.autoBackupSummary())

        // Explicitly turn off -> summary shows Off
        state.disableAutoBackup()
        withTimeout(3000) {
            while (shownMessages.isEmpty()) delay(10)
        }
        assertEquals(listOf(EnglishStrings.labelAutoBackupDisabled), shownMessages)
        state.autoBackupUri = settingsService.autoBackupUriFlow.first()
        assertEquals(EnglishStrings.labelAutoBackupOff, state.autoBackupSummary())

        // 1-click default re-enable -> Documents/Fitnez2/
        shownMessages.clear()
        state.enableDefaultAutoBackup()
        withTimeout(3000) {
            while (shownMessages.isEmpty()) delay(10)
        }
        assertEquals(listOf(EnglishStrings.labelAutoBackupEnabled), shownMessages)
        val defaultLocation = settingsService.autoBackupUriFlow.first()
        val defaultTime = settingsService.autoBackupLastTimeFlow.first()
        assertEquals(AutoBackupService.DEFAULT_DOCUMENTS_LOCATION, defaultLocation)
        state.autoBackupUri = defaultLocation
        state.autoBackupLastTime = defaultTime
        state.autoBackupLastError = null

        assertEquals("Documents/Fitnez2/", state.autoBackupFolderPath)
        assertTrue(state.autoBackupSummary(now = Instant.ofEpochMilli(defaultTime!!)).startsWith("Documents/Fitnez2 · "))

        // Change folder -> custom SAF tree URI
        shownMessages.clear()
        val treeUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ABackups%2FFitnez2")
        state.onAutoBackupFolderSelected(treeUri)
        withTimeout(3000) {
            while (shownMessages.isEmpty()) delay(10)
        }
        assertEquals(listOf(EnglishStrings.labelAutoBackupEnabled), shownMessages)

        val persistedUri = settingsService.autoBackupUriFlow.first()
        val persistedTime = settingsService.autoBackupLastTimeFlow.first()
        state.autoBackupUri = persistedUri
        state.autoBackupLastTime = persistedTime
        state.autoBackupLastError = null

        assertEquals("Backups/Fitnez2/", state.autoBackupFolderPath)
        val summary = state.autoBackupSummary(now = Instant.ofEpochMilli(persistedTime!!))
        assertTrue(summary.startsWith("Backups/Fitnez2 · "))

        state.autoBackupLastError = "Permission revoked"
        assertEquals(EnglishStrings.labelAutoBackupFolderError, state.autoBackupSummary())

        shownMessages.clear()
        state.showAutoBackupDialog = true
        state.disableAutoBackup()
        withTimeout(3000) {
            while (shownMessages.isEmpty()) delay(10)
        }
        assertFalse(state.showAutoBackupDialog)
        assertEquals(null, settingsService.autoBackupUriFlow.first())
        assertEquals(listOf(EnglishStrings.labelAutoBackupDisabled), shownMessages)
    }

    @Test
    fun resetTutorials_invokesCallbackAndShowsSnackbar() {
        val state = createState()
        state.resetTutorials()

        assertEquals(1, resetTutorialsCalls)
        assertEquals(listOf(EnglishStrings.labelTutorialsReset), shownMessages)
    }
}
