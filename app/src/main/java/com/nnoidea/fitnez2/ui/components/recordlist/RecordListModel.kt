package com.nnoidea.fitnez2.ui.components.recordlist

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise

sealed class RecordDisplayItem {
    data class DateHeader(val date: Long) : RecordDisplayItem()
    data class RecordGroup(
        val records: List<RecordWithExercise>,
        val isLight: Boolean
    ) : RecordDisplayItem()
    data object LoadingMore : RecordDisplayItem()
}

data class FlattenedRecordRow(
    val recordItem: RecordWithExercise,
    val groupIndex: Int,
    val lastIndex: Int,
    val isLight: Boolean
)

fun flattenRecordGroups(items: List<RecordDisplayItem>): List<FlattenedRecordRow> =
    items.filterIsInstance<RecordDisplayItem.RecordGroup>().flatMap { group ->
        val lastIdx = group.records.lastIndex
        group.records.mapIndexed { idx, recordItem ->
            FlattenedRecordRow(
                recordItem = recordItem,
                groupIndex = idx,
                lastIndex = lastIdx,
                isLight = group.isLight
            )
        }
    }

fun snapshotRowLightFlags(rows: List<FlattenedRecordRow>): Map<String, Boolean> =
    rows.associate { it.recordItem.record.id to it.isLight }

fun resolveRowIsLight(
    row: FlattenedRecordRow,
    frozenLightByRecordId: Map<String, Boolean>?
): Boolean = frozenLightByRecordId?.get(row.recordItem.record.id) ?: row.isLight

fun recordCardShape(prevSame: Boolean, nextSame: Boolean): Shape = when {
    !prevSame && !nextSame -> RoundedCornerShape(28.dp)
    !prevSame && nextSame -> RoundedCornerShape(28.dp, 28.dp, 4.dp, 4.dp)
    prevSame && !nextSame -> RoundedCornerShape(4.dp, 4.dp, 28.dp, 28.dp)
    else -> RoundedCornerShape(4.dp)
}

fun prepareRecordDisplayItems(
    records: List<Record>,
    exerciseMap: Map<String, String>,
    useAlternatingColors: Boolean,
    rolloverHour: Int = 0
): List<RecordDisplayItem> {
    if (records.isEmpty()) return emptyList()

    val dayGroups = mutableListOf<Triple<Long, List<RecordWithExercise>, Boolean>>()

    val oldestFirst = records.reversed()

    var currentExerciseName: String? = null
    var currentGroup = mutableListOf<RecordWithExercise>()
    var isLight = true
    var currentDayDate: Long? = null

    fun flushGroup() {
        val dayDate = currentDayDate
        if (currentGroup.isNotEmpty() && dayDate != null) {
            dayGroups.add(Triple(dayDate, currentGroup.toList(), isLight))
            isLight = !isLight
            currentGroup = mutableListOf()
        }
    }

    for (record in oldestFirst) {
        val exerciseName = exerciseMap[record.exerciseId] ?: globalLocalization.labelUnknownExercise

        if (currentDayDate == null || !TimeUtils.isSameDay(currentDayDate, record.date, rolloverHour)) {
            flushGroup()
            currentDayDate = record.date
            isLight = true
            currentExerciseName = null
        }

        if (exerciseName != currentExerciseName && currentGroup.isNotEmpty()) {
            flushGroup()
        }

        currentExerciseName = exerciseName
        currentGroup.add(RecordWithExercise(record, exerciseName))
    }

    flushGroup()

    val result = mutableListOf<RecordDisplayItem>()
    var lastDayDate: Long? = null

    for ((dayDate, groupRecords, groupIsLight) in dayGroups.reversed()) {
        if (lastDayDate == null || !TimeUtils.isSameDay(lastDayDate, dayDate, rolloverHour)) {
            result.add(RecordDisplayItem.DateHeader(dayDate))
        }
        lastDayDate = dayDate
        result.add(RecordDisplayItem.RecordGroup(
            records = groupRecords.reversed(),
            isLight = if (useAlternatingColors) groupIsLight else true
        ))
    }

    return result
}

fun prepareRecordDisplayItems(
    workoutItems: List<WorkoutRecordWithExercise>,
    useAlternatingColors: Boolean = true,
    rolloverHour: Int = 0
): List<RecordDisplayItem> {
    if (workoutItems.isEmpty()) return emptyList()

    val records = workoutItems.map { item ->
        Record(
            id = item.workoutRecord.id,
            exerciseId = item.workoutRecord.exerciseId,
            sets = item.workoutRecord.sets,
            reps = item.workoutRecord.reps,
            weight = item.workoutRecord.weight,
            date = 0L
        )
    }
    val exerciseMap = workoutItems.associate { it.workoutRecord.exerciseId to it.exerciseName }
    return prepareRecordDisplayItems(
        records = records,
        exerciseMap = exerciseMap,
        useAlternatingColors = useAlternatingColors,
        rolloverHour = rolloverHour
    )
}
