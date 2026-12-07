package com.nnoidea.fitnez2.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import com.nnoidea.fitnez2.BuildConfig
import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Maintains a daily JSON backup in the default `Documents/Fitnez2` folder (via MediaStore) or
 * a user-selected SAF folder and updates today's file whenever workout or exercise data changes.
 */
class AutoBackupService(
    private val context: Context,
    private val database: AppDatabase,
    private val settingsService: SettingsService,
    private val backupService: BackupService,
    private val versionName: String = BuildConfig.VERSION_NAME,
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
    private val nowProvider: () -> Instant = { Instant.now() },
    private val zoneIdProvider: () -> ZoneId = { ZoneId.systemDefault() },
    private val documentsExporter: suspend (String) -> Result<Unit> = { fileName ->
        backupService.exportToDocumentsFolder(DEFAULT_DOCUMENTS_RELATIVE_DIR, fileName)
    },
    private val treeExporter: suspend (Uri, String) -> Result<Unit> = { treeUri, fileName ->
        backupService.exportToTree(treeUri, fileName)
    }
) {
    private val writeMutex = Mutex()

    suspend fun enableDefault(): Result<Unit> {
        val previousLocation = settingsService.autoBackupUriFlow.first()
        releaseSafPermissionIfNeeded(previousLocation)

        settingsService.setAutoBackupUri(DEFAULT_DOCUMENTS_LOCATION)
        settingsService.setAutoBackupLastError(null)
        return runBackupNow()
    }

    suspend fun enable(treeUri: Uri): Result<Unit> {
        val previousLocation = settingsService.autoBackupUriFlow.first()
        val uriString = treeUri.toString()

        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, rwFlags)
        }
        if (previousLocation != uriString) {
            releaseSafPermissionIfNeeded(previousLocation)
        }

        settingsService.setAutoBackupUri(uriString)
        settingsService.setAutoBackupLastError(null)
        return runBackupNow()
    }

    suspend fun disable() {
        val existingLocation = settingsService.autoBackupUriFlow.first()
        releaseSafPermissionIfNeeded(existingLocation)
        settingsService.setAutoBackupUri(null)
        settingsService.setAutoBackupLastTime(null)
        settingsService.setAutoBackupLastError(null)
    }

    private fun releaseSafPermissionIfNeeded(storedLocation: String?) {
        if (storedLocation != null && storedLocation.startsWith("content://")) {
            val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.releasePersistableUriPermission(storedLocation.toUri(), rwFlags)
            }
        }
    }

    suspend fun runBackupNow(): Result<Unit> = writeMutex.withLock {
        val location = settingsService.autoBackupUriFlow.first() ?: return Result.success(Unit)
        val now = nowProvider()
        val date = now.atZone(zoneIdProvider()).toLocalDate()
        val fileName = dailyFileName(date, versionName)

        val result = if (location == DEFAULT_DOCUMENTS_LOCATION) {
            documentsExporter(fileName)
        } else {
            treeExporter(location.toUri(), fileName)
        }
        if (result.isSuccess) {
            settingsService.setAutoBackupLastTime(now.toEpochMilli())
            settingsService.setAutoBackupLastError(null)
        } else {
            val message = result.exceptionOrNull()?.message ?: "Auto-backup error"
            Log.e(TAG, "Auto-backup failed: $message", result.exceptionOrNull())
            settingsService.setAutoBackupLastError(message)
        }
        return result
    }

    suspend fun observeDatabaseChanges() {
        database.invalidationTracker
            .createFlow("exercise", "record", "workout", "workout_record", emitInitialState = false)
            .collectLatest {
                delay(debounceMs)
                runBackupNow()
            }
    }

    companion object {
        private const val TAG = "AutoBackupService"
        const val DEFAULT_DEBOUNCE_MS = 1_000L
        const val DEFAULT_DOCUMENTS_RELATIVE_DIR = SettingsRepository.DEFAULT_AUTO_BACKUP_RELATIVE_DIR
        const val DEFAULT_DOCUMENTS_LOCATION = SettingsRepository.DEFAULT_AUTO_BACKUP_LOCATION

        fun dailyFileName(
            date: LocalDate,
            versionName: String = BuildConfig.VERSION_NAME
        ): String = "${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}-fitnez2-$versionName-auto.json"

        fun manualFileName(
            date: LocalDate,
            versionName: String = BuildConfig.VERSION_NAME
        ): String = "${date.format(DateTimeFormatter.ISO_LOCAL_DATE)}-fitnez2-$versionName-manual.json"

        fun extractFolderDisplayPath(location: String): String {
            if (location == DEFAULT_DOCUMENTS_LOCATION) {
                return "$DEFAULT_DOCUMENTS_RELATIVE_DIR/"
            }
            val decoded = Uri.decode(location)
            if (decoded.contains(':')) {
                val relative = decoded.substringAfterLast(':').trim('/')
                return if (relative.isNotEmpty()) "$relative/" else "Backup/"
            }
            val fallback = decoded.trimEnd('/').substringAfterLast('/').ifBlank { "Backup" }
            return "$fallback/"
        }
    }
}
