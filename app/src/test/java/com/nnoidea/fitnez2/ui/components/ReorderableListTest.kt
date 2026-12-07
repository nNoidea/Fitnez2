package com.nnoidea.fitnez2.ui.components

import com.nnoidea.fitnez2.data.entities.WorkoutRecord
import com.nnoidea.fitnez2.data.models.WorkoutRecordWithExercise
import com.nnoidea.fitnez2.ui.components.recordlist.flattenRecordGroups
import com.nnoidea.fitnez2.ui.components.recordlist.prepareRecordDisplayItems
import com.nnoidea.fitnez2.ui.components.recordlist.resolveRowIsLight
import com.nnoidea.fitnez2.ui.components.recordlist.snapshotRowLightFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReorderableListTest {

    private fun isRowKey(key: Any): Boolean = key is String && key.startsWith("row_")

    @Test
    fun findSwapTargetIndex_downwardAndUpward_swapsPastNeighborMidpoint() {
        val visible = listOf(
            ReorderItemBounds(key = "top_spacer_anchor", index = 0, offset = 0, size = 40),
            ReorderItemBounds(key = "row_a", index = 1, offset = 40, size = 100), // center 90
            ReorderItemBounds(key = "row_b", index = 2, offset = 140, size = 100), // center 190
            ReorderItemBounds(key = "row_c", index = 3, offset = 240, size = 100) // center 290
        )

        // Dragging row_a down, visualCenter = 135 + 50 = 185 (< 190) -> no swap yet
        assertNull(
            findSwapTargetIndex(
                draggedKey = "row_a",
                draggedVisualTop = 135f,
                draggedSize = 100,
                dragDeltaY = 10f,
                visibleItems = visible,
                isDraggableKey = ::isRowKey
            )
        )

        // Dragging row_a down past row_b midpoint: visualCenter = 145 + 50 = 195 (> 190) -> swap to 2
        assertEquals(
            2,
            findSwapTargetIndex(
                draggedKey = "row_a",
                draggedVisualTop = 145f,
                draggedSize = 100,
                dragDeltaY = 10f,
                visibleItems = visible,
                isDraggableKey = ::isRowKey
            )
        )

        // Dragging row_b up past row_a midpoint: visualCenter = 35 + 50 = 85 (< 90) -> swap to 1
        assertEquals(
            1,
            findSwapTargetIndex(
                draggedKey = "row_b",
                draggedVisualTop = 35f,
                draggedSize = 100,
                dragDeltaY = -10f,
                visibleItems = visible,
                isDraggableKey = ::isRowKey
            )
        )
    }

    @Test
    fun findSwapTargetIndex_respectsBoundariesNonDraggableKeysAndUnequalRowHeights() {
        val visible = listOf(
            ReorderItemBounds(key = "top_spacer_anchor", index = 0, offset = 0, size = 40),
            ReorderItemBounds(key = "row_titled", index = 1, offset = 40, size = 90), // center 85
            ReorderItemBounds(key = "row_untitled", index = 2, offset = 130, size = 60) // center 160
        )

        // Moving row_titled up toward non-draggable spacer -> boundary guard returns null
        assertNull(
            findSwapTargetIndex(
                draggedKey = "row_titled",
                draggedVisualTop = 10f,
                draggedSize = 90,
                dragDeltaY = -5f,
                visibleItems = visible,
                isDraggableKey = ::isRowKey
            )
        )

        // Moving last draggable item down -> boundary guard returns null
        assertNull(
            findSwapTargetIndex(
                draggedKey = "row_untitled",
                draggedVisualTop = 200f,
                draggedSize = 60,
                dragDeltaY = 5f,
                visibleItems = visible,
                isDraggableKey = ::isRowKey
            )
        )

        // After row_titled (size 90) swaps down into index 2 (now size 60) at visualTop = 120f,
        // stationary finger (dragDeltaY = 0f) has visualCenter = 150f, neighbor center = 85f -> no reverse bounce
        val postSwap = listOf(
            ReorderItemBounds(key = "top_spacer_anchor", index = 0, offset = 0, size = 40),
            ReorderItemBounds(key = "row_untitled", index = 1, offset = 40, size = 90), // center 85
            ReorderItemBounds(key = "row_titled", index = 2, offset = 130, size = 60) // center 160
        )
        assertNull(
            findSwapTargetIndex(
                draggedKey = "row_titled",
                draggedVisualTop = 120f,
                draggedSize = 60,
                dragDeltaY = 0f,
                visibleItems = postSwap,
                isDraggableKey = ::isRowKey
            )
        )

        // Unknown key -> null
        assertNull(
            findSwapTargetIndex(
                draggedKey = "row_missing",
                draggedVisualTop = 100f,
                draggedSize = 60,
                dragDeltaY = 5f,
                visibleItems = visible,
                isDraggableKey = ::isRowKey
            )
        )
    }

    @Test
    fun findSwapTargetIndex_stationaryFingerDuringAutoScroll_swapsWhenThresholdCrossed() {
        val visible = listOf(
            ReorderItemBounds(key = "row_a", index = 0, offset = 100, size = 80),
            ReorderItemBounds(key = "row_b", index = 1, offset = 180, size = 80) // center 220
        )

        assertEquals(
            1,
            findSwapTargetIndex(
                draggedKey = "row_a",
                draggedVisualTop = 190f, // visualCenter = 230 > 220
                draggedSize = 80,
                dragDeltaY = 0f,
                visibleItems = visible,
                isDraggableKey = ::isRowKey
            )
        )
    }

    @Test
    fun computeAutoScrollDeltaPx_handlesTopMiddleBottomAndInvalidEdges() {
        assertEquals(0f, computeAutoScrollDeltaPx(500f, 0, 1000, edgeZonePx = 100f, maxSpeedPxPerFrame = 20f), 0.01f)
        assertEquals(0f, computeAutoScrollDeltaPx(50f, 0, 1000, edgeZonePx = 0f, maxSpeedPxPerFrame = 20f), 0.01f)

        val topDelta = computeAutoScrollDeltaPx(25f, 0, 1000, edgeZonePx = 100f, maxSpeedPxPerFrame = 20f)
        assertTrue("Expected negative top scroll delta, got $topDelta", topDelta < 0f)
        assertEquals(-15f, topDelta, 0.01f)

        val bottomDelta = computeAutoScrollDeltaPx(975f, 0, 1000, edgeZonePx = 100f, maxSpeedPxPerFrame = 20f)
        assertTrue("Expected positive bottom scroll delta, got $bottomDelta", bottomDelta > 0f)
        assertEquals(15f, bottomDelta, 0.01f)
    }

    @Test
    fun flattenRecordGroups_preservesOrderAndMergesAdjacentSameExerciseAcrossDifferentDates() {
        val workoutItems = listOf(
            WorkoutRecordWithExercise(
                workoutRecord = WorkoutRecord(
                    id = "wr-1",
                    workoutId = "w-1",
                    exerciseId = "ex-bench",
                    sets = 3,
                    reps = 10,
                    weight = 80.0,
                    date = 1_000_000L
                ),
                exerciseName = "Bench Press"
            ),
            WorkoutRecordWithExercise(
                workoutRecord = WorkoutRecord(
                    id = "wr-2",
                    workoutId = "w-1",
                    exerciseId = "ex-bench",
                    sets = 3,
                    reps = 8,
                    weight = 85.0,
                    date = 900_000_000L // Different calendar day; workout grouping ignores record dates
                ),
                exerciseName = "Bench Press"
            ),
            WorkoutRecordWithExercise(
                workoutRecord = WorkoutRecord(
                    id = "wr-3",
                    workoutId = "w-1",
                    exerciseId = "ex-squat",
                    sets = 4,
                    reps = 6,
                    weight = 100.0,
                    date = 900_000_000L
                ),
                exerciseName = "Squat"
            )
        )

        val displayItems = prepareRecordDisplayItems(workoutItems)
        val flattened = flattenRecordGroups(displayItems)

        assertEquals(listOf("wr-1", "wr-2", "wr-3"), flattened.map { it.recordItem.record.id })
        assertEquals(0, flattened[0].groupIndex)
        assertEquals(1, flattened[0].lastIndex)
        assertEquals(1, flattened[1].groupIndex)
        assertEquals(1, flattened[1].lastIndex)
        assertEquals(0, flattened[2].groupIndex)
        assertEquals(0, flattened[2].lastIndex)
        assertTrue(flattened[0].isLight != flattened[2].isLight)
    }

    @Test
    fun snapshotRowLightFlags_andResolveRowIsLight_freezesDuringDragAndResetsAfterDrop() {
        val beforeDrag = listOf(
            WorkoutRecordWithExercise(
                workoutRecord = WorkoutRecord(id = "wr-b1", workoutId = "w", exerciseId = "ex-b", sets = 3, reps = 10, weight = 80.0),
                exerciseName = "Bench Press"
            ),
            WorkoutRecordWithExercise(
                workoutRecord = WorkoutRecord(id = "wr-b2", workoutId = "w", exerciseId = "ex-b", sets = 3, reps = 8, weight = 85.0),
                exerciseName = "Bench Press"
            ),
            WorkoutRecordWithExercise(
                workoutRecord = WorkoutRecord(id = "wr-s1", workoutId = "w", exerciseId = "ex-s", sets = 4, reps = 6, weight = 100.0),
                exerciseName = "Squat"
            )
        )
        val initialRows = flattenRecordGroups(prepareRecordDisplayItems(beforeDrag))
        val frozen = snapshotRowLightFlags(initialRows)
        // Bottom group starts isLight = true, alternating upward: [Bench(false), Bench(false), Squat(true)]
        assertEquals(mapOf("wr-b1" to false, "wr-b2" to false, "wr-s1" to true), frozen)

        val reorderedRows = flattenRecordGroups(prepareRecordDisplayItems(listOf(beforeDrag[1], beforeDrag[2], beforeDrag[0])))
        val shiftTopOrder = listOf(beforeDrag[2], beforeDrag[0], beforeDrag[1])
        val shiftTopRows = flattenRecordGroups(prepareRecordDisplayItems(shiftTopOrder))
        // Live colors after move: wr-s1 = false (group 0), wr-b1 = true (group 1), wr-b2 = true (group 1)
        assertEquals(listOf(false, true, true), shiftTopRows.map { it.isLight })
        // While frozen during drag: wr-s1 stays true, wr-b1 stays false, wr-b2 stays false!
        assertEquals(listOf(true, false, false), shiftTopRows.map { resolveRowIsLight(it, frozen) })
        // After drop (frozen == null): resolves cleanly to new alternating colors
        assertEquals(listOf(false, true, true), shiftTopRows.map { resolveRowIsLight(it, null) })
        // Unknown record ID falls back to live row.isLight
        val unknownRow = reorderedRows.first().let {
            it.copy(recordItem = it.recordItem.copy(record = it.recordItem.record.copy(id = "unknown-id")))
        }
        assertEquals(unknownRow.isLight, resolveRowIsLight(unknownRow, frozen))
    }

    @Test
    fun findSwapTargetIndex_emptySingleAndMultiStepSwaps() {
        assertNull(
            findSwapTargetIndex(
                draggedKey = "row_a",
                draggedVisualTop = 100f,
                draggedSize = 80,
                dragDeltaY = 10f,
                visibleItems = emptyList(),
                isDraggableKey = ::isRowKey
            )
        )
        val single = listOf(ReorderItemBounds(key = "row_a", index = 0, offset = 0, size = 80))
        assertNull(findSwapTargetIndex("row_a", 50f, 80, 10f, single, ::isRowKey))
        assertNull(findSwapTargetIndex("row_a", -50f, 80, -10f, single, ::isRowKey))

        val three = listOf(
            ReorderItemBounds("row_a", 0, 0, 80), // center 40
            ReorderItemBounds("row_b", 1, 80, 80), // center 120
            ReorderItemBounds("row_c", 2, 160, 80) // center 200
        )
        assertEquals(1, findSwapTargetIndex("row_a", 90f, 80, 10f, three, ::isRowKey))
        val afterFirstSwap = listOf(
            ReorderItemBounds("row_b", 0, 0, 80),
            ReorderItemBounds("row_a", 1, 80, 80),
            ReorderItemBounds("row_c", 2, 160, 80)
        )
        assertEquals(2, findSwapTargetIndex("row_a", 170f, 80, 10f, afterFirstSwap, ::isRowKey))
    }

    @Test
    fun computeAutoScrollDeltaPx_clampsPastViewportEdgesAndZeroSpeed() {
        assertEquals(0f, computeAutoScrollDeltaPx(10f, 0, 1000, edgeZonePx = 100f, maxSpeedPxPerFrame = 0f), 0.01f)
        assertEquals(-20f, computeAutoScrollDeltaPx(-150f, 0, 1000, edgeZonePx = 100f, maxSpeedPxPerFrame = 20f), 0.01f)
        assertEquals(20f, computeAutoScrollDeltaPx(1200f, 0, 1000, edgeZonePx = 100f, maxSpeedPxPerFrame = 20f), 0.01f)
    }
}
