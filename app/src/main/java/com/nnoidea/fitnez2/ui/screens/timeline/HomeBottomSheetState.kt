package com.nnoidea.fitnez2.ui.screens.timeline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import com.nnoidea.fitnez2.ui.common.UiSignal
import com.nnoidea.fitnez2.ui.components.bottomsheet.PredictiveBottomSheetState
import com.nnoidea.fitnez2.service.ExerciseService
import com.nnoidea.fitnez2.service.RecordService
import com.nnoidea.fitnez2.service.SettingsService
import com.nnoidea.fitnez2.service.WorkoutService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * BottomSheet state for the Home screen: persists records to the database
 * and scrolls the history list up.
 */
@Stable
class HomeBottomSheetState(
    scope: kotlinx.coroutines.CoroutineScope,
    private val recordService: RecordService,
    private val workoutService: WorkoutService,
    exerciseService: ExerciseService,
    settingsService: SettingsService,
    keyboardController: androidx.compose.ui.platform.SoftwareKeyboardController?,
    focusManager: androidx.compose.ui.focus.FocusManager,
    context: android.content.Context,
    maxOffset: Float,
    minOffset: Float,
    onHapticFeedback: (Int) -> Unit,
    private val onEmitSignal: suspend (UiSignal) -> Unit = {},
    private val onShowMessage: (String) -> Unit = {},
    private val getRolloverHour: () -> Int = { 0 }
) : PredictiveBottomSheetState(
    scope = scope,
    exerciseService = exerciseService,
    settingsService = settingsService,
    keyboardController = keyboardController,
    focusManager = focusManager,
    context = context,
    maxOffset = maxOffset,
    minOffset = minOffset,
    onHapticFeedback = onHapticFeedback
) {

    var workouts by mutableStateOf<List<Workout>>(emptyList())
    var emptyWorkoutIds by mutableStateOf<Set<String>>(emptySet())
    var selectedWorkout by mutableStateOf<Workout?>(null)
    var selectedWorkoutRecords by mutableStateOf<List<WorkoutRecordWithExercise>>(emptyList())
    var editingDay by mutableStateOf<LocalDate?>(null)
        private set

    private val addMutex = Mutex()

    fun enterDayEditMode(day: LocalDate) {
        val rolloverHour = getRolloverHour()
        if (TimeUtils.isFutureWorkoutDay(day, rolloverHour)) return
        editingDay = day
    }

    fun exitDayEditMode() {
        editingDay = null
    }

    private suspend fun resolveInsertTimestamps(count: Int): List<Long>? {
        val now = System.currentTimeMillis()
        val rolloverHour = getRolloverHour()
        val targetDay = editingDay ?: TimeUtils.getWorkoutLocalDate(now, rolloverHour)
        val dayStart = TimeUtils.getWorkoutDayStartEpochMillis(targetDay, rolloverHour)
        val dayEnd = TimeUtils.getWorkoutDayEndEpochMillis(targetDay, rolloverHour)
        val existingOnDay = recordService.getRecordsByDateRange(dayStart, dayEnd)
        val plan = planTargetDatesForDay(
            targetDay = targetDay,
            existingDayRecords = existingOnDay,
            count = count,
            rolloverHour = rolloverHour,
            nowMillis = now
        )
        if (plan.limitReached) return null
        if (plan.shiftedExisting.isNotEmpty()) {
            recordService.updateRecordDates(plan.shiftedExisting)
            onEmitSignal(UiSignal.RecordsUpdated(plan.shiftedExisting))
        }
        return plan.newDates
    }

    override val hasSelectionWarning: Boolean
        get() = selectedWorkout?.id in emptyWorkoutIds

    override val hasActiveWorkoutSelection: Boolean
        get() = selectedWorkout != null

    override fun onFallbackExerciseSelected(exercise: Exercise) {
        scope.launch { loadInputsForExercise(exercise.id, recordService::getLatestRecordByExerciseId) }
    }

    override var selectedExerciseName: String?
        get() = if (selectedWorkout != null) {
            workouts.find { it.id == selectedWorkout?.id }?.name ?: overrideExerciseName
        } else {
            exercises.find { it.id == selectedExerciseId }?.name ?: overrideExerciseName
        }
        set(value) {
            overrideExerciseName = value
        }

    init {
        scope.launch { initializeLatestSession(recordService) }
        scope.launch { 
            workoutService.getAllWorkoutsFlow().collect { currentWorkouts -> 
                workouts = currentWorkouts 
                if (selectedWorkout != null && currentWorkouts.none { it.id == selectedWorkout?.id }) {
                    selectedWorkout = null
                    selectedWorkoutRecords = emptyList()
                    selectFallbackExercise()
                }
            } 
        }
        scope.launch {
            workoutService.getEmptyWorkoutIdsFlow().collect { ids ->
                emptyWorkoutIds = ids
                val activeWorkout = selectedWorkout
                if (activeWorkout != null) {
                    selectedWorkoutRecords = workoutService.getRecordsForWorkout(activeWorkout.id)
                }
            }
        }
    }

    override fun onExerciseSelected(exercise: Exercise, closeDialog: Boolean) {
        super.onExerciseSelected(exercise, closeDialog)
        selectedWorkout = null
        selectedWorkoutRecords = emptyList()
        scope.launch { loadInputsForExercise(exercise.id, recordService::getLatestRecordByExerciseId) }
    }

    fun onWorkoutSelected(workout: Workout, closeDialog: Boolean) {
        selectedWorkout = workout
        selectedExerciseId = null
        selectedExerciseName = workout.name
        if (closeDialog) {
            showExerciseSelection = false
        }
        scope.launch {
            selectedWorkoutRecords = workoutService.getRecordsForWorkout(workout.id)
        }
    }

    override fun onAddClick() {
        scope.launch {
            addMutex.withLock {
                try {
                    performAddLocked()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private suspend fun performAddLocked() {
        val workout = selectedWorkout
        if (workout != null) {
            logSelectedWorkout(workout)
            return
        }

        val exerciseId = selectedExerciseId ?: (exerciseService.getAllExercises().firstOrNull()?.id?.also {
            selectedExerciseId = it
        })
        if (exerciseId == null) {
            promptExerciseSelection(onShowMessage)
            return
        }

        val inputs = validateAndDismissInput() ?: return
        val timestamps = resolveInsertTimestamps(1)
        if (timestamps == null) {
            onHapticFeedback(android.view.HapticFeedbackConstants.REJECT)
            onShowMessage(globalLocalization.errorDailyRecordLimitReached)
            return
        }

        val newRecord = recordService.createRecord(
            exerciseId = exerciseId,
            sets = inputs.sets,
            reps = inputs.reps,
            weight = inputs.weight,
            date = timestamps.first()
        )
        onEmitSignal(UiSignal.RecordInserted(newRecord.id))
        onEmitSignal(UiSignal.ScrollToRecord(newRecord.id))
        onHapticFeedback(android.view.HapticFeedbackConstants.GESTURE_START)
    }

    private suspend fun logSelectedWorkout(workout: Workout) {
        val freshRecords = workoutService.getRecordsForWorkout(workout.id)
        selectedWorkoutRecords = freshRecords
        if (freshRecords.isEmpty()) {
            selectorPromptTrigger++
            onHapticFeedback(android.view.HapticFeedbackConstants.REJECT)
            onShowMessage(globalLocalization.errorWorkoutEmpty)
            return
        }
        dismissInput()
        val timestamps = resolveInsertTimestamps(freshRecords.size)
        if (timestamps == null) {
            onHapticFeedback(android.view.HapticFeedbackConstants.REJECT)
            onShowMessage(globalLocalization.errorDailyRecordLimitReached)
            return
        }

        // Insert in reverse order with strictly increasing timestamps so the newest item
        // in Room (ORDER BY date DESC, orderNumber DESC, id DESC) matches the custom order.
        var lastInsertedId = ""
        freshRecords.reversed().forEachIndexed { idx, workoutRecord ->
            val record = recordService.createRecord(
                exerciseId = workoutRecord.workoutRecord.exerciseId,
                sets = workoutRecord.workoutRecord.sets,
                reps = workoutRecord.workoutRecord.reps,
                weight = workoutRecord.workoutRecord.weight,
                date = timestamps[idx]
            )
            lastInsertedId = record.id
            onEmitSignal(UiSignal.RecordInserted(lastInsertedId))
        }
        onEmitSignal(UiSignal.ScrollToRecord(lastInsertedId))
        onHapticFeedback(android.view.HapticFeedbackConstants.GESTURE_START)
    }
}
