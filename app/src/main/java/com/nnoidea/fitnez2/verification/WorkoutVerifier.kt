package com.nnoidea.fitnez2.verification

import com.nnoidea.fitnez2.core.localization.globalLocalization

object WorkoutVerifier {

    fun validateName(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            throw IllegalArgumentException(globalLocalization.errorWorkoutNameBlank)
        }
        return trimmed
    }

    fun validateWorkoutRecord(sets: Int, reps: Int, weight: Double) {
        require(sets > 0) { globalLocalization.errorSetsPositive }
        require(reps > 0) { globalLocalization.errorRepsPositive }
        require(!weight.isNaN() && !weight.isInfinite()) { globalLocalization.errorWeightInvalid }
    }
}
