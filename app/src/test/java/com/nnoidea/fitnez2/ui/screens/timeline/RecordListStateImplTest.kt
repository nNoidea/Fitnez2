package com.nnoidea.fitnez2.ui.screens.timeline

import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.getLatestRecords
import com.nnoidea.fitnez2.ui.RecordingHaptics
import com.nnoidea.fitnez2.ui.common.GlobalUiState
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RecordListStateImplTest {

    @get:Rule val composeRule = createComposeRule()

    private val feedback = RecordingHaptics()
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var recordService: RecordService
    private lateinit var exerciseService: ExerciseService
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
        settingsService = SettingsService(context)
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        globalUiState = GlobalUiState(scope = testScope, settingsService = settingsService)
    }

    @After
    fun tearDown() {
        testScope.cancel()
        database.close()
    }

    private fun createRecordListState(
        filterExerciseIds: List<String>? = null,
        targetDate: Long? = null,
        scope: CoroutineScope = testScope
    ): RecordListStateImpl {
        return RecordListStateImpl(
            scope = scope,
            recordService = recordService,
            globalUiState = globalUiState,
            haptics = HapticEngine(feedback),
            filterExerciseIds = filterExerciseIds,
            targetDate = targetDate
        )
    }

    private suspend fun loadHistory(records: List<Record>, filterIds: List<String>? = null): RecordListStateImpl {
        database.recordDao().insertAll(records)
        val state = createRecordListState(filterIds)
        state.exerciseMap = records.associate { it.exerciseId to it.exerciseId }
        collectHistory(state)
        return state
    }

    private fun RecordListStateImpl.visibleIds() = uiItems.filterIsInstance<RecordDisplayItem.RecordGroup>()
        .flatMap { group -> group.records.map { it.record.id } }

    private fun waitForPage(condition: () -> Boolean) {
        composeRule.waitUntil(5_000) {
            composeRule.waitForIdle()
            condition()
        }
    }

    private fun collectHistory(state: RecordListStateImpl) {
        composeRule.setContent {
            LaunchedEffect(state) { state.collectHistory() }
        }
        waitForPage { state.initialLoadDone }
    }

    private fun RecordListStateImpl.page(older: Boolean = true) {
        val before = pages
        val index = before.placeholdersBefore + if (older) before.items.lastIndex else 0
        composeRule.runOnIdle { accessRecord(index) }
        waitForPage {
            val after = pages
            if (older) after.placeholdersAfter < before.placeholdersAfter
            else after.placeholdersBefore < before.placeholdersBefore
        }
    }

    @Test
    fun failedRoomPage_offersRetryAndRecovers() = checkHistoryRetry(null)

    @Test
    fun failedRoomPage_delayedInvalidationDoesNotCancelRetry() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val row = recordService.createRecord(exercise.id, 2, 8, 40.0, 1_700_000_000_000L)
        val state = createRecordListState(targetDate = null)
        state.exerciseMap = mapOf(exercise.id to exercise.name)
        val db = database.openHelper.writableDatabase
        db.execSQL("ALTER TABLE record RENAME COLUMN date TO unavailable")
        composeRule.setContent { LaunchedEffect(state) { state.collectHistory() } }
        waitForPage { globalUiState.snackbarHostState.currentSnackbarData != null }
        val snackbar = requireNotNull(globalUiState.snackbarHostState.currentSnackbarData)
        // Trigger a Room invalidation on "record" while initial load is in LoadState.Error
        // (simulating a delayed refreshAsync() from a prior write arriving on a contended runner).
        db.execSQL("UPDATE record SET sets = sets")
        database.invalidationTracker.refreshAsync()
        delay(100)
        composeRule.waitForIdle()
        assertTrue(
            "Retry snackbar must not be cancelled by a table invalidation during initial LoadState.Error",
            globalUiState.snackbarHostState.currentSnackbarData === snackbar
        )
        db.execSQL("ALTER TABLE record RENAME COLUMN unavailable TO date")
        snackbar.performAction()
        waitForPage { state.visibleIds() == listOf(row.id) }
    }

    @Test
    fun failedCalendarLookup_offersRetryAndRecovers() = checkHistoryRetry(1_700_000_000_000L)

    private fun checkHistoryRetry(targetDate: Long?) = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val row = recordService.createRecord(exercise.id, 2, 8, 40.0, 1_700_000_000_000L)
        val state = createRecordListState(targetDate = targetDate)
        state.exerciseMap = mapOf(exercise.id to exercise.name)
        // Temporarily make the query fail on this test's disposable in-memory database.
        val db = database.openHelper.writableDatabase
        db.execSQL("ALTER TABLE record RENAME COLUMN date TO unavailable")
        composeRule.setContent { LaunchedEffect(state) { state.collectHistory() } }
        waitForPage { globalUiState.snackbarHostState.currentSnackbarData != null }
        val snackbar = requireNotNull(globalUiState.snackbarHostState.currentSnackbarData)
        assertEquals(globalLocalization.errorHistoryLoad, snackbar.visuals.message)
        assertEquals(globalLocalization.labelRetry, snackbar.visuals.actionLabel)
        db.execSQL("ALTER TABLE record RENAME COLUMN unavailable TO date")
        snackbar.performAction()
        waitForPage { state.visibleIds() == listOf(row.id) }
    }

    @Test
    fun filteredHistory_continuesPastEvictedPagesWithoutDuplicates() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(401) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i / 3, 400 - i) }
        val state = loadHistory(records, listOf(exercise.id))
        repeat(7) { state.page() }
        val retained = state.visibleIds()
        assertTrue(retained.size in 200..300)
        assertEquals(records.takeLast(retained.size).map { it.id }, retained)
    }

    @Test
    fun filteredHistory_loadingNewerKeepsBothSelectedExercisesAndExcludesOthers() = runBlocking {
        val selected = listOf("Exercise A", "Exercise B").map { exerciseService.createExercise(it).id }
        val other = exerciseService.createExercise("Exercise C")
        val records = List(350) { i -> Record("r$i", selected[i % 2], 2, 8, 40.0, 1_700_000_000_000L - i * 2L) }
        val unrelated = records.map { it.copy(id = "other-${it.id}", exerciseId = other.id, date = it.date + 1) }
        val state = loadHistory(records + unrelated, selected)
        repeat(5) { state.page() }
        assertTrue(state.hasNewer)
        // Paging may evict the entire 100-row initial page, then prepend 50 rows at a time.
        while (state.hasNewer) state.page(older = false)
        assertEquals(300, state.visibleIds().size)
        assertEquals(records.take(300).map { it.id }, state.visibleIds())
    }

    @Test
    fun editBeyondLoadedPage_keepsInterveningHistoryReachable() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val day = 86_400_000L
        val records = List(150) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * day) }
        val state = loadHistory(records)
        assertEquals(100, state.visibleIds().size)
        val target = records.last().date - day
        state.onEditRecordsTimestamp(listOf(records.first()), target)
        waitForPage { state.visibleIds().firstOrNull() == "r1" }
        assertEquals(target, recordService.getRecordById("r0")?.date)
        state.page()
        assertEquals(150, recordService.getTotalRecordCount())
        assertEquals(150, state.visibleIds().size)
        assertEquals(recordService.getLatestRecords(150).map { it.id }, state.visibleIds())
    }

    @Test
    fun editBeyondNewerEdge_keepsNewerPagesReachable() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(350) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * 86_400_000L) }
        val state = loadHistory(records)
        repeat(5) { state.page() }
        assertTrue(state.hasNewer)
        composeRule.runOnIdle { state.accessRecord(records.lastIndex) }
        state.onEditRecordsTimestamp(listOf(records.last()), records.first().date + 1000)
        waitForPage { state.visibleIds().lastOrNull() == "r348" }
        while (state.hasNewer) state.page(older = false)
        assertEquals(recordService.getLatestRecords(state.visibleIds().size).map { it.id }, state.visibleIds())
    }

    @Test
    fun incomingChanges_includeOnlyRecordsInsideLoadedRange() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(101) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * 86_400_000L) }
        val state = loadHistory(records)
        recordService.createRecord(exercise.id, 2, 8, 40.0, records.last().date - 1000)
        waitForPage { state.pages.size == 102 }
        assertEquals(100, state.visibleIds().size)
        recordService.updateRecordDates(listOf(records.last().copy(date = records.first().date - 1000)))
        waitForPage { state.visibleIds().getOrNull(1) == records.last().id }
        state.page()
        assertEquals(recordService.getLatestRecords(102).map { it.id }, state.visibleIds())
    }

    @Test
    fun movingAlmostEntirePage_refillsHistoryWithoutWaitingForScroll() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(101) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * 1000L) }
        val state = loadHistory(records)
        recordService.updateRecordDates(records.take(99).map { it.copy(date = it.date - 86_400_000L) })
        waitForPage { state.visibleIds().firstOrNull() == "r99" }
        assertEquals(listOf("r99", "r100"), state.visibleIds().take(2))
    }

    @Test
    fun movingWholePage_reloadsFromNewestRecord() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(101) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * 1000L) }
        val state = loadHistory(records)
        recordService.updateRecordDates(records.take(100).map { it.copy(date = it.date - 86_400_000L) })
        waitForPage { state.visibleIds().firstOrNull() == "r100" }
        assertEquals(recordService.getLatestRecords(100).map { it.id }, state.visibleIds())
    }

    @Test
    fun movingMostOfLastPage_refillsFromNewerRecords() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val records = List(301) { i -> Record("r$i", exercise.id, 2, 8, 40.0, 1_700_000_000_000L - i * 1000L) }
        val state = loadHistory(records)
        repeat(5) { state.page() }
        recordService.updateRecordDates(records.drop(2).map { it.copy(date = it.date + 86_400_000L) })
        waitForPage { state.visibleIds().lastOrNull() == "r1" }
        assertEquals(listOf("r0", "r1"), state.visibleIds().takeLast(2))
    }

    @Test
    fun editIntoFullDay_countsEveryRecordEvenWithDuplicateTimes() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val target = java.time.LocalDate.of(2024, 6, 1).atTime(13, 0)
            .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val source = Record("source", exercise.id, 2, 8, 40.0, target - 86_400_000L)
        val fullDay = List(500) { i -> source.copy(id = "r$i", date = target + i / 2, orderNumber = i % 2) }
        database.recordDao().insertAll(fullDay + source)
        createRecordListState().onEditRecordsTimestamp(listOf(source), target)
        withTimeout(5_000) {
            while (globalUiState.snackbarHostState.currentSnackbarData == null &&
                recordService.getRecordById(source.id)?.date == source.date
            ) delay(10)
        }
        assertEquals(source.date, recordService.getRecordById(source.id)?.date)
        val message = globalUiState.snackbarHostState.currentSnackbarData?.visuals?.message
        assertEquals(globalLocalization.errorDailyRecordLimitReached, message)
    }

    @Test
    fun loadInitial_populatesUiItemsWithRecords() = runBlocking {
        val squat = exerciseService.createExercise("Squat")
        recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 100.0, date = 1000L)
        recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 105.0, date = 2000L)

        val state = createRecordListState()
        state.exerciseMap = mapOf(squat.id to squat.name)
        collectHistory(state)

        withTimeout(3000) {
            while (state.uiItems.isEmpty()) {
                delay(20)
            }
        }

        assertTrue("uiItems should not be empty after initial load", state.uiItems.isNotEmpty())
    }

    @Test
    fun showTimestampFor_updatesTimestampTokenMap() = runBlocking {
        val state = createRecordListState()
        val recordId = "rec_123"

        state.showTimestampFor(recordId)
        assertNotNull(state.timestampTokens[recordId])
    }

    @Test
    fun onDeleteRequest_deletesRecordFromService() = runBlocking {
        val squat = exerciseService.createExercise("Squat")
        val rec = recordService.createRecord(squat.id, 3, 10, 100.0, 1000L)

        val state = createRecordListState()
        state.onDeleteRequest(rec)

        withTimeout(3000) {
            while (recordService.getTotalRecordCount() > 0) {
                delay(20)
            }
        }

        assertEquals(0, recordService.getTotalRecordCount())
    }

    @Test
    fun staleGroupDelete_keepsRemainingRecordsAndReportsFailure() = checkFailedDeletion(undo = false)

    @Test
    fun undoAfterExerciseDeletion_reportsFailureWithoutRestoringOrphans() = checkFailedDeletion(undo = true)

    private fun checkFailedDeletion(undo: Boolean) = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val row = Record("current", exercise.id, 2, 8, 40.0, 1_700_000_000_000L)
        val state = loadHistory(listOf(row))
        if (undo) {
            state.onDeleteRequest(row)
            waitForPage { globalUiState.snackbarHostState.currentSnackbarData != null }
            exerciseService.deleteExercise(exercise.id)
            globalUiState.snackbarHostState.currentSnackbarData!!.performAction()
        } else {
            state.onDeleteGroupRequest(listOf(row, row.copy(id = "already-deleted")))
        }
        waitForPage {
            globalUiState.snackbarHostState.currentSnackbarData?.visuals?.message == globalLocalization.errorHistoryUpdate
        }
        val expected = if (undo) emptyList() else listOf(row.id)
        waitForPage { state.visibleIds() == expected }
        assertEquals(expected.size, recordService.getTotalRecordCount())
    }

    @Test
    fun undoBeforePagingShowsDeletion_revealsRestoredRecordWithoutTimeout() = runBlocking {
        val exercise = exerciseService.createExercise("Exercise A")
        val record = recordService.createRecord(exercise.id, 3, 10, 80.0, 1000L)
        val clock = TestCoroutineScheduler()
        val state = createRecordListState(scope = CoroutineScope(testScope.coroutineContext + StandardTestDispatcher(clock)))
        state.exerciseMap = mapOf(exercise.id to exercise.name)
        val collector = testScope.launch { state.collectHistory() }
        waitForPage {
            clock.runCurrent()
            state.visibleIds() == listOf(record.id)
        }
        // Keep the original page, as when Room combines both invalidations into one refresh.
        collector.cancel()
        waitForPage {
            clock.runCurrent()
            collector.isCompleted
        }
        state.onDeleteRequest(record)
        waitForPage {
            clock.runCurrent()
            globalUiState.snackbarHostState.currentSnackbarData != null
        }
        assertTrue(state.visibleIds().isEmpty())
        assertEquals(0, recordService.getTotalRecordCount())
        globalUiState.snackbarHostState.currentSnackbarData!!.performAction()
        waitForPage {
            clock.runCurrent()
            state.visibleIds() == listOf(record.id)
        }
        assertEquals(listOf(record), recordService.getLatestRecords())
    }

    @Test
    fun undoGroupDeletion_confirmsOnceAndRestoresEveryRecord() = runBlocking {
        val exercise = exerciseService.createExercise("Squat")
        val records = listOf(1000L, 2000L).map { recordService.createRecord(exercise.id, 3, 10, 80.0, it) }
        createRecordListState().onDeleteGroupRequest(records)
        withTimeout(3_000) {
            while (globalUiState.snackbarHostState.currentSnackbarData == null) delay(20)
            assertEquals(0, recordService.getTotalRecordCount())
            globalUiState.snackbarHostState.currentSnackbarData!!.performAction()
            while (recordService.getTotalRecordCount() != records.size) delay(20)
        }
        assertEquals(listOf(HapticFeedbackType.Confirm), feedback.events)
    }

    @Test
    fun onUpdateRequest_updatesRecordInService() = runBlocking {
        val squat = exerciseService.createExercise("Squat")
        val rec = recordService.createRecord(squat.id, 3, 10, 100.0, 1000L)

        val state = createRecordListState()
        val updated = rec.copy(sets = 5, reps = 15, weight = 110.0)
        state.onUpdateRequest(updated)

        withTimeout(3000) {
            while (recordService.getRecordById(rec.id)?.sets != 5) {
                delay(20)
            }
        }

        val fetched = recordService.getRecordById(rec.id)
        assertEquals(5, fetched?.sets)
        assertEquals(15, fetched?.reps)
        assertEquals(110.0, fetched?.weight ?: 0.0, 0.001)
    }

    @Test
    fun updateExerciseMap_whenExerciseDeleted_immediatelyRemovesItsRecords() = runBlocking {
        val squat = exerciseService.createExercise("Squat")
        val bench = exerciseService.createExercise("Bench")
        recordService.createRecord(squat.id, sets = 3, reps = 10, weight = 100.0, date = 1000L)
        recordService.createRecord(bench.id, sets = 3, reps = 10, weight = 80.0, date = 2000L)

        val state = createRecordListState()
        state.exerciseMap = mapOf(squat.id to squat.name, bench.id to bench.name)
        collectHistory(state)

        withTimeout(3000) {
            while (state.uiItems.size < 3) {
                delay(20)
            }
        }

        // Delete squat: database cascades deletion, and exerciseMap updates without squat
        exerciseService.deleteExercise(squat.id)
        state.exerciseMap = mapOf(bench.id to bench.name)

        // uiItems must immediately exclude squat records without reloading/restarting
        val recordGroups = state.uiItems.filterIsInstance<RecordDisplayItem.RecordGroup>()
        val hasSquat = recordGroups.any { group -> group.records.any { it.record.exerciseId == squat.id } }
        assertFalse("uiItems must immediately exclude deleted exercise records", hasSquat)
    }
}
