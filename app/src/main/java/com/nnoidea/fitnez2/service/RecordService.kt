package com.nnoidea.fitnez2.service

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.room.withTransaction
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.verification.RecordVerifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class RecordService(private val database: AppDatabase) {

    private val dao get() = database.recordDao()

    suspend fun getRecordById(recordId: String): Record? = dao.getRecordById(recordId)

    fun history(exerciseIds: List<String>? = null, dayEnd: Long? = null): Flow<PagingData<Record>> = flow {
        val config = PagingConfig(pageSize = 50, initialLoadSize = 100, prefetchDistance = 10, maxSize = 300)
        // Calendar navigation opens the full timeline with context on both sides of the target.
        val start = if (dayEnd != null && exerciseIds == null) {
            (dao.countRecordsAfter(dayEnd) - config.initialLoadSize / 2).coerceAtLeast(0)
        } else 0
        val pager = Pager(config, initialKey = start) {
            if (exerciseIds == null) dao.history() else dao.historyForExercises(exerciseIds)
        }
        emitAll(pager.flow)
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
}
