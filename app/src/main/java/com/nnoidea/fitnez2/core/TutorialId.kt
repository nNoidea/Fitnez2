package com.nnoidea.fitnez2.core

enum class TutorialId(val tag: String) {
    TIMELINE("timeline"),
    EXERCISE_PICKER("exercise_picker"),
    WORKOUT("workout"),
    MONTHLY("monthly"),
    GRAPH("graph")
}

// Use the release versionCode when adding or revising a step. Leave other steps unchanged.
enum class TutorialStep(val version: Int) {
    UNFOLD(600),
    DELETE(600),
    DRAG(600),
    DATE_HEADER(600),
    MOVE_DAY(600),
    TIMESTAMP(600),
    EDIT_EXERCISE(600),
    WORKOUT_REORDER(600),
    WORKOUT_DELETE(600),
    MONTHLY_TAP(600),
    MONTHLY_HOLD(600),
    MAX_WEIGHT(600),
    VOLUME(600),
    ONE_RM(600)
}
