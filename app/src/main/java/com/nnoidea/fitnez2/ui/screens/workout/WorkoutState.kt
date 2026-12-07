package com.nnoidea.fitnez2.ui.screens.workout

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import com.nnoidea.fitnez2.service.WorkoutService
import com.nnoidea.fitnez2.ui.common.LocalExerciseService
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalWorkoutService
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.prepareRecordDisplayItems
import com.nnoidea.fitnez2.ui.components.recordlist.smoothScrollToTop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class WorkoutState(
    private val workoutId: String?,
    private val workoutService: WorkoutService,
    private val scope: CoroutineScope,
    val listState: LazyListState,
    private val onBack: () -> Unit,
    private val onShowMessage: (String) -> Unit
) {
    var workoutName by mutableStateOf("")
    val workoutItems = mutableStateListOf<WorkoutRecordWithExercise>()
    private var initialWorkoutName by mutableStateOf("")
    private var initialItems by mutableStateOf<List<WorkoutRecordWithExercise>>(emptyList())

    // null = hidden, false = no-name variant, true = unsaved-with-save variant
    var dialogVariant by mutableStateOf<Boolean?>(null)
    var showDeleteDialog by mutableStateOf(false)

    val isEditingExisting: Boolean get() = workoutId != null
    val hasName: Boolean get() = workoutName.isNotBlank()
    val hasRecords: Boolean get() = workoutItems.isNotEmpty()
    val hasUnsavedChanges: Boolean
        get() = (workoutName != initialWorkoutName) || (workoutItems.toList() != initialItems)

    val displayItems: List<RecordDisplayItem>
        get() = prepareRecordDisplayItems(workoutItems.toList())

    suspend fun loadInitial() {
        if (workoutId == null) return
        val workout = workoutService.getWorkoutById(workoutId)
        if (workout != null) {
            workoutName = workout.name
            initialWorkoutName = workout.name
        }
        val records = workoutService.getRecordsForWorkout(workoutId)
        workoutItems.clear()
        workoutItems.addAll(records)
        initialItems = records.toList()
    }

    fun pruneDeletedExercises(validExerciseIds: Set<String>) {
        workoutItems.removeAll { !validExerciseIds.contains(it.workoutRecord.exerciseId) }
    }

    fun handleBack() {
        when {
            !hasUnsavedChanges -> onBack()
            hasName && !hasRecords -> onBack()
            !hasName && hasRecords -> dialogVariant = false
            else -> dialogVariant = true
        }
    }

    fun dismissDialog() {
        dialogVariant = null
    }

    fun requestDeleteWorkout() {
        if (workoutId != null) {
            showDeleteDialog = true
        }
    }

    fun dismissDeleteDialog() {
        showDeleteDialog = false
    }

    fun confirmDeleteWorkout() {
        val targetId = workoutId ?: return
        scope.launch {
            workoutService.getWorkoutById(targetId)?.let { workout ->
                workoutService.deleteWorkout(workout)
            }
            showDeleteDialog = false
            onBack()
        }
    }

    fun addRecord(newRecord: WorkoutRecordWithExercise) {
        val wasAtTop = listState.firstVisibleItemIndex <= 1
        workoutItems.add(0, newRecord)
        scope.launch {
            if (wasAtTop) {
                listState.scrollToItem(0)
            } else {
                listState.smoothScrollToTop()
            }
        }
    }

    fun deleteRecord(recordId: String) {
        workoutItems.removeAll { it.workoutRecord.id == recordId }
    }

    fun moveRecord(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        if (fromIndex !in workoutItems.indices || toIndex !in workoutItems.indices) return
        val moved = workoutItems.removeAt(fromIndex)
        workoutItems.add(toIndex, moved)
    }

    fun updateRecord(record: Record) {
        val index = workoutItems.indexOfFirst { it.workoutRecord.id == record.id }
        if (index != -1) {
            workoutItems[index] = workoutItems[index].copy(
                workoutRecord = workoutItems[index].workoutRecord.copy(
                    sets = record.sets,
                    reps = record.reps,
                    weight = record.weight
                )
            )
        }
    }

    fun onSaveClick() {
        when {
            workoutName.isBlank() -> onShowMessage(globalLocalization.errorWorkoutNameBlank)
            workoutItems.isEmpty() -> onShowMessage(globalLocalization.errorWorkoutNoExercises)
            else -> saveWorkoutAndExit()
        }
    }

    fun saveWorkoutAndExit() {
        scope.launch {
            if (performSave()) {
                dialogVariant = null
                onBack()
            }
        }
    }

    suspend fun performSave(): Boolean {
        val trimmedName = workoutName.trim()
        val existing = workoutService.getWorkoutByName(trimmedName)
        val isSelf = (existing != null) && (workoutId != null) && (existing.id == workoutId)
        if (existing != null && !isSelf) {
            onShowMessage(globalLocalization.errorWorkoutAlreadyExists(trimmedName))
            return false
        }

        val targetWorkoutId = if (workoutId != null) {
            workoutService.updateWorkout(Workout(id = workoutId, name = trimmedName))
            workoutService.deleteRecordsByWorkoutId(workoutId)
            workoutId
        } else {
            workoutService.createWorkout(trimmedName).id
        }

        workoutItems.forEachIndexed { index, item ->
            workoutService.addRecordToWorkout(
                workoutId = targetWorkoutId,
                exerciseId = item.workoutRecord.exerciseId,
                sets = item.workoutRecord.sets,
                reps = item.workoutRecord.reps,
                weight = item.workoutRecord.weight,
                orderNumber = index
            )
        }
        return true
    }
}

@Composable
fun rememberWorkoutState(
    workoutId: String?,
    onBack: () -> Unit
): WorkoutState {
    val workoutService = LocalWorkoutService.current
    val exerciseService = LocalExerciseService.current
    val globalUiState = LocalGlobalUiState.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val state = remember(workoutId, workoutService, globalUiState, onBack) {
        WorkoutState(
            workoutId = workoutId,
            workoutService = workoutService,
            scope = scope,
            listState = listState,
            onBack = onBack,
            onShowMessage = { globalUiState.showSnackbar(it) }
        )
    }

    LaunchedEffect(state, workoutId) {
        state.loadInitial()
    }

    val exercises by exerciseService.getAllExercisesFlow().collectAsState(initial = null)
    LaunchedEffect(state, exercises) {
        val currentExercises = exercises ?: return@LaunchedEffect
        state.pruneDeletedExercises(currentExercises.asSequence().map { it.id }.toSet())
    }

    return state
}
