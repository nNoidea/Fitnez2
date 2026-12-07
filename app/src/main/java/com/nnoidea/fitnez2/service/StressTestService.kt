package com.nnoidea.fitnez2.service

import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.StressTestManager

/**
 * Service facade for running database stress tests from developer tools without exposing
 * [AppDatabase] or [StressTestManager] directly to the UI layer.
 */
class StressTestService(private val database: AppDatabase) {
    suspend fun runStressTest(onProgress: (Float, String) -> Unit) {
        StressTestManager.performStressTest(database, onProgress)
    }
}
