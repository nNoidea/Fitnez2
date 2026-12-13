package com.nnoidea.fitnez2.service

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.room.withTransaction
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.verification.RecordVerifier
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

class RecordService(private val database: AppDatabase) {

    private val dao get() = database.recordDao()

    suspend fun getRecordById(recordId: String): Record? = dao.getRecordById(recordId)

    fun history(exerciseIds: List<String>? = null, dayEnd: Long? = null): Flow<PagingData<Record>> = channelFlow {
        val tableVersion = AtomicLong(0L)
        val activeSource = AtomicReference<VersionCheckedPagingSource?>(null)
        launch {
            database.invalidationTracker.createFlow("record", emitInitialState = false).collect {
                tableVersion.incrementAndGet()
                activeSource.get()?.invalidateIfLoaded()
            }
        }
        val config = PagingConfig(pageSize = 50, initialLoadSize = 100, prefetchDistance = 10, maxSize = 300)
        // Calendar navigation opens the full timeline with context on both sides of the target.
        val start = if (dayEnd != null && exerciseIds == null) {
            (dao.countRecordsAfter(dayEnd) - config.initialLoadSize / 2).coerceAtLeast(0)
        } else 0
        val pager = Pager(config, initialKey = start) {
            val delegate = if (exerciseIds == null) dao.history() else dao.historyForExercises(exerciseIds)
            VersionCheckedPagingSource(delegate, tableVersion).also { activeSource.set(it) }
        }
        pager.flow.collect { send(it) }
    }

    suspend fun getRecordsByExerciseId(exerciseId: String, limit: Int = 100): List<Record> =
        dao.getRecordsByExerciseId(exerciseId, limit)

    fun getRecordsByExerciseIdFlow(exerciseId: String): Flow<List<Record>> =
        dao.getRecordsByExerciseIdFlow(exerciseId)

    suspend fun getLatestRecord(): RecordWithExercise? = dao.getLatestRecord()

    suspend fun getLatestRecordByExerciseId(exerciseId: String): RecordWithExercise? =
        dao.getLatestRecordByExerciseId(exerciseId)

    suspend fun getTotalRecordCount(): Int = dao.getTotalRecordCount()

    fun getRecordsByDateRangeFlow(startDate: Long, endDate: Long): Flow<List<Record>> =
        dao.getRecordsByDateRangeFlow(startDate, endDate)

    suspend fun getRecordsByDateRange(startDate: Long, endDate: Long): List<Record> =
        dao.getRecordsByDateRange(startDate, endDate)

    suspend fun createRecord(exerciseId: String, sets: Int, reps: Int, weight: Double, date: Long): Record {
        RecordVerifier.validateRecord(sets, reps, weight)
        val maxOrderNumber = dao.getMaxOrderNumberForDate(exerciseId, date)
        val record = Record(
            exerciseId = exerciseId,
            sets = sets,
            reps = reps,
            weight = weight,
            date = date,
            orderNumber = maxOrderNumber + 1
        )
        dao.insertRecord(record)
        return record
    }

    suspend fun createRecords(requests: List<NewRecordRequest>): List<Record> {
        if (requests.isEmpty()) return emptyList()
        requests.forEach { RecordVerifier.validateRecord(it.sets, it.reps, it.weight) }
        return database.withTransaction {
            requests.map { req ->
                val maxOrderNumber = dao.getMaxOrderNumberForDate(req.exerciseId, req.date)
                val record = Record(
                    exerciseId = req.exerciseId,
                    sets = req.sets,
                    reps = req.reps,
                    weight = req.weight,
                    date = req.date,
                    orderNumber = maxOrderNumber + 1
                )
                dao.insertRecord(record)
                record
            }
        }
    }

    suspend fun updateRecord(id: String, sets: Int, reps: Int, weight: Double): Record {
        RecordVerifier.validateRecord(sets, reps, weight)
        val existing = dao.getRecordById(id)
            ?: throw IllegalArgumentException(globalLocalization.errorRecordNotFoundById(id))
        val record = existing.copy(sets = sets, reps = reps, weight = weight)
        dao.updateRecord(record)
        return record
    }

    suspend fun updateRecordDates(updatedRecords: List<Record>): List<Record> {
        if (updatedRecords.isEmpty()) return emptyList()
        return database.withTransaction {
            val persisted = updatedRecords.map { target ->
                val existing = dao.getRecordById(target.id)
                    ?: throw IllegalArgumentException(globalLocalization.errorRecordNotFoundById(target.id))
                existing.copy(date = target.date, orderNumber = target.orderNumber)
            }
            dao.updateRecords(persisted)
            persisted
        }
    }

    suspend fun deleteRecords(ids: Set<String>): List<Record> = database.withTransaction {
        ids.map { id ->
            val record = dao.getRecordById(id) ?: throw IllegalArgumentException(globalLocalization.errorRecordNotFoundById(id))
            dao.deleteRecord(record)
            record
        }
    }

    suspend fun restoreRecords(records: List<Record>) {
        records.forEach { RecordVerifier.validateRecord(it.sets, it.reps, it.weight) }
        dao.insertAll(records)
    }

    data class NewRecordRequest(
        val exerciseId: String,
        val sets: Int,
        val reps: Int,
        val weight: Double,
        val date: Long
    )
}

/**
 * Guards against Room 2.8.x's CommonLimitOffsetImpl dropping table invalidations that arrive
 * during initialLoad() before refreshComplete is flipped to true.
 */
private class VersionCheckedPagingSource(
    private val delegate: PagingSource<Int, Record>,
    private val tableVersion: AtomicLong
) : PagingSource<Int, Record>() {

    private val hasLoadedPage = AtomicBoolean(false)

    init {
        delegate.registerInvalidatedCallback { invalidate() }
        registerInvalidatedCallback { delegate.invalidate() }
    }

    override val jumpingSupported: Boolean get() = delegate.jumpingSupported
    override val keyReuseSupported: Boolean get() = delegate.keyReuseSupported

    override fun getRefreshKey(state: PagingState<Int, Record>): Int? = delegate.getRefreshKey(state)

    /**
     * Only invalidate once at least one page has loaded; invalidations during initialLoad() are
     * caught via [tableVersion] below, and invalidations while in initial LoadState.Error must
     * not churn the failed source and cancel the user's Retry snackbar.
     */
    fun invalidateIfLoaded() {
        if (hasLoadedPage.get()) invalidate()
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Record> {
        val versionBefore = tableVersion.get()
        val result = delegate.load(params)
        if (result is LoadResult.Page) {
            hasLoadedPage.set(true)
            if (invalid || tableVersion.get() != versionBefore) {
                invalidate()
                return LoadResult.Invalid()
            }
        }
        return result
    }
}
