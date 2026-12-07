package com.nnoidea.fitnez2.service

import android.content.Context
import com.nnoidea.fitnez2.data.AppDatabase

/**
 * Single composition-root container holding the app's service graph.
 */
class AppContainer(
    context: Context,
    database: AppDatabase,
    val settingsService: SettingsService = SettingsService(context)
) {
    val exerciseService = ExerciseService(database)
    val recordService = RecordService(database)
    val workoutService = WorkoutService(database)
    val backupService = BackupService(context, database)
    val autoBackupService = AutoBackupService(context, database, settingsService, backupService)
    val stressTestService = StressTestService(database)
}
