package com.nnoidea.fitnez2.core

enum class TutorialId(val tag: String) {
    TIMELINE("timeline"),
    EXERCISE_PICKER("exercise_picker"),
    WORKOUT("workout"),
    MONTHLY("monthly"),
    GRAPH("graph");

    val version: Int
        get() = TutorialStep.entries.filter { it.tutorial == this }.maxOf { it.version }

    val storageKey: String
        get() = if (version == 0) tag else "$tag@$version"

    // A bare key is a dismissal from before section versioning.
    fun dismissedVersion(keys: Set<String>): Int? = keys.mapNotNull { key ->
        when {
            key == tag -> 0
            key.startsWith("$tag@") -> key.substringAfter('@').toIntOrNull()
            else -> null
        }
    }.maxOrNull()
}

// Set version to the release versionCode only when adding or revising a step.
enum class TutorialStep(val tutorial: TutorialId, val version: Int) {
    UNFOLD(TutorialId.TIMELINE, 0),
    DELETE(TutorialId.TIMELINE, 0),
    DRAG(TutorialId.TIMELINE, 600),
    DATE_HEADER(TutorialId.TIMELINE, 600),
    MOVE_DAY(TutorialId.TIMELINE, 600),
    TIMESTAMP(TutorialId.TIMELINE, 600),
    EDIT_EXERCISE(TutorialId.EXERCISE_PICKER, 0),
    WORKOUT_REORDER(TutorialId.WORKOUT, 0),
    WORKOUT_DELETE(TutorialId.WORKOUT, 0),
    MONTHLY_TAP(TutorialId.MONTHLY, 600),
    MONTHLY_HOLD(TutorialId.MONTHLY, 600),
    MAX_WEIGHT(TutorialId.GRAPH, 600),
    VOLUME(TutorialId.GRAPH, 600),
    ONE_RM(TutorialId.GRAPH, 600)
}
