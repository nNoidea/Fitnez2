package com.nnoidea.fitnez2.service

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.room.withTransaction
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.data.entities.WorkoutRecord
import com.nnoidea.fitnez2.data.models.BackupData
import com.nnoidea.fitnez2.data.models.ExportedExercise
import com.nnoidea.fitnez2.data.models.ExportedRecord
import com.nnoidea.fitnez2.data.models.ExportedWorkout
import com.nnoidea.fitnez2.data.models.ExportedWorkoutRecord
import com.nnoidea.fitnez2.verification.ExerciseVerifier
import com.nnoidea.fitnez2.verification.RecordVerifier
import com.nnoidea.fitnez2.verification.WorkoutVerifier
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class BackupService(
    private val context: Context,
    private val database: AppDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val gson = Gson()

    suspend fun exportData(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        try {
            val backupData = buildBackupData()
            writeBackupJson(uri, backupData)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("BackupService", "Export failed", e)
            Result.failure(e)
        }
    }

    /**
     * Exports the current database into [fileName] inside the SAF directory [treeUri],
     * overwriting the file in place if it already exists or creating it otherwise.
     */
    suspend fun exportToTree(treeUri: Uri, fileName: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            val backupData = buildBackupData()
            val targetUri = findOrCreateDocumentInTree(treeUri, fileName)
            writeBackupJson(targetUri, backupData)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("BackupService", "Auto-backup export failed", e)
            Result.failure(e)
        }
    }

    /**
     * Exports the current database into [fileName] inside a shared MediaStore directory such as
     * `Documents/Fitnez2`, overwriting today's entry or recreating it if the folder/file was deleted.
     */
    suspend fun exportToDocumentsFolder(
        relativeDir: String,
        fileName: String
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            val backupData = buildBackupData()
            val normalizedDir = relativeDir.trim('/')
            val collectionUri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val existingUri = findExistingMediaStoreEntry(collectionUri, normalizedDir, fileName)
            if (existingUri != null) {
                try {
                    writeBackupJson(existingUri, backupData)
                    return@withContext Result.success(Unit)
                } catch (e: Exception) {
                    Log.w("BackupService", "Existing MediaStore backup unavailable, recreating", e)
                    runCatching { context.contentResolver.delete(existingUri, null, null) }
                }
            }
            insertAndWriteMediaStoreEntry(collectionUri, normalizedDir, fileName, backupData)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("BackupService", "Auto-backup Documents export failed", e)
            Result.failure(e)
        }
    }

    private suspend fun buildBackupData(): BackupData {
        val exercises = database.exerciseDao().getAllExercises()
        val workouts = database.workoutDao().getAllWorkouts()
        val workoutRecords = database.workoutDao().getAllWorkoutRecords()
        val workoutRecordsByWorkout = workoutRecords.groupBy { it.workoutId }

        val exportedData = exercises.map { exercise ->
            val exerciseRecords = database.recordDao().getRecordsByExerciseId(exercise.id, limit = 100000)
                .map { ExportedRecord(it.id, it.sets, it.reps, it.weight, it.date) }
            ExportedExercise(exercise.id, exercise.name, exerciseRecords)
        }

        val exportedWorkouts = workouts.map { workout ->
            val wr = (workoutRecordsByWorkout[workout.id] ?: emptyList()).map {
                ExportedWorkoutRecord(
                    id = it.id,
                    exerciseId = it.exerciseId,
                    sets = it.sets,
                    reps = it.reps,
                    weight = it.weight,
                    date = it.date
                )
            }
            ExportedWorkout(
                id = workout.id,
                name = workout.name,
                records = wr
            )
        }

        return BackupData(data = exportedData, workouts = exportedWorkouts)
    }

    private fun writeBackupJson(uri: Uri, backupData: BackupData) {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Unable to open output stream for $uri")
        stream.use { outputStream ->
            OutputStreamWriter(outputStream).use { writer ->
                gson.toJson(backupData, writer)
            }
        }
    }

    private fun findOrCreateDocumentInTree(treeUri: Uri, fileName: String): Uri {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )

        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                if (idIdx >= 0 && nameIdx >= 0 && cursor.getString(nameIdx) == fileName) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(idIdx))
                }
            }
        }

        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
        return DocumentsContract.createDocument(resolver, parentDocUri, "application/json", fileName)
            ?: throw IOException("Unable to create backup file '$fileName' in $treeUri")
    }

    private fun findExistingMediaStoreEntry(
        collectionUri: Uri,
        normalizedDir: String,
        fileName: String
    ): Uri? {
        val stem = fileName.removeSuffix(".json")
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "(${MediaStore.MediaColumns.DISPLAY_NAME} = ? OR " +
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?) AND " +
            "(${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} = ?)"
        val selectionArgs = arrayOf(fileName, "$stem (%).json", "$normalizedDir/", normalizedDir)
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

        context.contentResolver.query(collectionUri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
            if (idIdx >= 0 && cursor.moveToFirst()) {
                val id = cursor.getLong(idIdx)
                return ContentUris.withAppendedId(collectionUri, id)
            }
        }
        return null
    }

    private fun insertAndWriteMediaStoreEntry(
        collectionUri: Uri,
        normalizedDir: String,
        fileName: String,
        backupData: BackupData
    ) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$normalizedDir/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val insertedUri = resolver.insert(collectionUri, values)
            ?: throw IOException("Unable to create MediaStore entry for '$fileName'")
        try {
            writeBackupJson(insertedUri, backupData)
            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(insertedUri, publishValues, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(insertedUri, null, null) }
            throw e
        }
    }

    suspend fun importData(uri: Uri): Result<Unit> = withContext(ioDispatcher) {
        try {
            val rawJsonString = readJsonText(uri)
            val backupData = parseBackupData(rawJsonString)
                ?: parseLegacyMinifiedBackup(rawJsonString)
                ?: throw IllegalArgumentException("Invalid backup file: data is missing")

            Log.d("BackupService", "Importing ${backupData.data.size} exercises...")
            persistBackupData(backupData)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("BackupService", "Import failed", e)
            Result.failure(e)
        }
    }

    private fun readJsonText(uri: Uri): String {
        var rawJsonString = ""
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            InputStreamReader(inputStream).use { reader ->
                rawJsonString = reader.readText()
            }
        }
        return rawJsonString
    }

    private fun parseBackupData(rawJsonString: String): BackupData? {
        return try {
            val parsed = gson.fromJson(rawJsonString, BackupData::class.java)
            @Suppress("SENSELESS_COMPARISON")
            parsed?.takeIf { it.data != null && it.data.isNotEmpty() }
        } catch (e: Exception) {
            Log.d("BackupService", "Standard deserialization failed", e)
            null
        }
    }

    private fun parseLegacyMinifiedBackup(rawJsonString: String): BackupData? {
        Log.d("BackupService", "Attempting legacy/minified import fallback...")
        return try {
            val mapType = object : TypeToken<Map<String, Any>>() {}.type
            val rawMap: Map<String, Any>? = gson.fromJson(rawJsonString, mapType)
            val minifiedData = (rawMap?.get("a") as? List<*>)?.mapNotNull { it as? Map<*, *> }
            if (minifiedData.isNullOrEmpty()) return null

            val convertedExercises = minifiedData.map { exMap ->
                val records = (exMap["b"] as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                    ?.map { rMap ->
                        ExportedRecord(
                            sets = (rMap["a"] as? Double)?.toInt() ?: 0,
                            reps = (rMap["b"] as? Double)?.toInt() ?: 0,
                            weight = (rMap["c"] as? Double) ?: 0.0,
                            date = (rMap["d"] as? Double)?.toLong() ?: 0L
                        )
                    } ?: emptyList()
                ExportedExercise(name = exMap["a"] as? String ?: "Unknown", records = records)
            }
            BackupData(version = 1, data = convertedExercises)
        } catch (e: Exception) {
            Log.e("BackupService", "Fallback failed", e)
            null
        }
    }

    private suspend fun persistBackupData(backupData: BackupData) {
        database.withTransaction {
            database.recordDao().deleteAllRecords()
            database.exerciseDao().deleteAllExercises()
            database.workoutDao().deleteAllWorkouts()

            val exerciseIdMap = mutableMapOf<String, String>()
            backupData.data.forEach { exported ->
                ExerciseVerifier.validateName(exported.name)
                val exerciseId = exported.id.ifEmpty { java.util.UUID.randomUUID().toString() }
                database.exerciseDao().insertExercise(Exercise(id = exerciseId, name = exported.name.trim()))
                exerciseIdMap[exported.id] = exerciseId

                val recordBatch = exported.records.orEmpty().map { r ->
                    RecordVerifier.validateRecord(r.sets, r.reps, r.weight)
                    Record(
                        id = r.id.ifEmpty { java.util.UUID.randomUUID().toString() },
                        exerciseId = exerciseId,
                        sets = r.sets,
                        reps = r.reps,
                        weight = r.weight,
                        date = r.date
                    )
                }
                recordBatch.chunked(500).forEach { chunk ->
                    database.recordDao().insertAll(chunk)
                }
            }

            backupData.workouts.orEmpty().forEach { exportedWorkout ->
                WorkoutVerifier.validateName(exportedWorkout.name)
                val workoutId = exportedWorkout.id.ifEmpty { java.util.UUID.randomUUID().toString() }
                database.workoutDao().insertWorkout(Workout(id = workoutId, name = exportedWorkout.name.trim()))

                val workoutRecordBatch = exportedWorkout.records.orEmpty().map { r ->
                    WorkoutRecord(
                        id = r.id.ifEmpty { java.util.UUID.randomUUID().toString() },
                        workoutId = workoutId,
                        exerciseId = exerciseIdMap[r.exerciseId] ?: r.exerciseId,
                        sets = r.sets,
                        reps = r.reps,
                        weight = r.weight,
                        date = r.date
                    )
                }
                workoutRecordBatch.chunked(500).forEach { chunk ->
                    database.workoutDao().insertAllWorkoutRecords(chunk)
                }
            }
        }
    }
}
