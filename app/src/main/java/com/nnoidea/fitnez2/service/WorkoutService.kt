package com.nnoidea.fitnez2.service

import com.nnoidea.fitnez2.data.AppDatabase
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.data.entities.WorkoutRecord
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.verification.WorkoutVerifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WorkoutService(private val database: AppDatabase) {

    private val dao get() = database.workoutDao()

    suspend fun createWorkout(name: String): Workout {
        val trimmedName = WorkoutVerifier.validateName(name)
        val existing = dao.getWorkoutByName(trimmedName)
        if (existing != null) {
            throw IllegalArgumentException(globalLocalization.errorWorkoutAlreadyExists(trimmedName))
        }
        val workout = Workout(name = trimmedName)
        dao.insertWorkout(workout)
        return workout
    }

    suspend fun updateWorkout(workout: Workout) {
        val trimmedName = WorkoutVerifier.validateName(workout.name)
        dao.updateWorkout(workout.copy(name = trimmedName))
    }

    suspend fun deleteWorkout(workout: Workout) {
        dao.deleteWorkout(workout)
    }

    suspend fun getWorkoutById(workoutId: String): Workout? = dao.getWorkoutById(workoutId)

    fun getAllWorkoutsFlow(): Flow<List<Workout>> = dao.getAllWorkoutsFlow()

    fun getEmptyWorkoutIdsFlow(): Flow<Set<String>> = dao.getEmptyWorkoutIdsFlow().map { it.toSet() }

    suspend fun getAllWorkouts(): List<Workout> = dao.getAllWorkouts()

    suspend fun getWorkoutByName(name: String): Workout? = dao.getWorkoutByName(name)

    suspend fun addRecordToWorkout(
        workoutId: String,
        exerciseId: String,
        sets: Int,
        reps: Int,
        weight: Double,
        orderNumber: Int = 0
    ): WorkoutRecord {
        WorkoutVerifier.validateWorkoutRecord(sets, reps, weight)
        val workoutRecord = WorkoutRecord(
            workoutId = workoutId,
            exerciseId = exerciseId,
            sets = sets,
            reps = reps,
            weight = weight,
            orderNumber = orderNumber
        )
        dao.insertWorkoutRecord(workoutRecord)
        return workoutRecord
    }

    suspend fun deleteRecordsByWorkoutId(workoutId: String) {
        dao.deleteRecordsByWorkoutId(workoutId)
    }

    suspend fun getRecordsForWorkout(workoutId: String): List<WorkoutRecordWithExercise> =
        dao.getRecordsForWorkout(workoutId)

    suspend fun deleteAllWorkouts() {
        dao.deleteAllWorkouts()
    }
}
