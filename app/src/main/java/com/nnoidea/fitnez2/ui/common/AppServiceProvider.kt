package com.nnoidea.fitnez2.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.nnoidea.fitnez2.service.AppContainer
import com.nnoidea.fitnez2.service.AutoBackupService
import com.nnoidea.fitnez2.service.BackupService
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.StressTestService
import com.nnoidea.fitnez2.service.WorkoutService

val LocalExerciseService = staticCompositionLocalOf<ExerciseService> {
    error("No ExerciseService provided")
}

val LocalRecordService = staticCompositionLocalOf<RecordService> {
    error("No RecordService provided")
}

val LocalWorkoutService = staticCompositionLocalOf<WorkoutService> {
    error("No WorkoutService provided")
}

val LocalSettingsService = staticCompositionLocalOf<SettingsService> {
    error("No SettingsService provided")
}

val LocalBackupService = staticCompositionLocalOf<BackupService> {
    error("No BackupService provided")
}

val LocalAutoBackupService = staticCompositionLocalOf<AutoBackupService> {
    error("No AutoBackupService provided")
}

val LocalStressTestService = staticCompositionLocalOf<StressTestService> {
    error("No StressTestService provided")
}

@Composable
fun ProvideAppServices(
    container: AppContainer,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalExerciseService provides container.exerciseService,
        LocalRecordService provides container.recordService,
        LocalWorkoutService provides container.workoutService,
        LocalSettingsService provides container.settingsService,
        LocalBackupService provides container.backupService,
        LocalAutoBackupService provides container.autoBackupService,
        LocalStressTestService provides container.stressTestService
    ) {
        content()
    }
}
