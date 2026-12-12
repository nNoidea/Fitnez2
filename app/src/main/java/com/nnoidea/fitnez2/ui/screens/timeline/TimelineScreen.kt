package com.nnoidea.fitnez2.ui.screens.timeline

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.components.HamburgerMenu
import com.nnoidea.fitnez2.ui.components.ScreenScaffold
import com.nnoidea.fitnez2.ui.components.dialog.MoveDayDialog
import com.nnoidea.fitnez2.ui.components.dialog.RecordDateTimeDialog
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.recordlist.RecordDisplayItem
import com.nnoidea.fitnez2.ui.components.recordlist.RecordList
import com.nnoidea.fitnez2.ui.components.tutorial.TimelineTutorialButton
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun TimelineScreen(
    targetDate: Long? = null,
    editMode: Boolean = false,
    onOpenDrawer: () -> Unit,
    onNavigateToWorkout: ((String?) -> Unit)? = null,
    bottomSheetState: HomeBottomSheetState = rememberHomeBottomSheetState()
) {
    val scope = rememberCoroutineScope()
    val globalUiState = LocalGlobalUiState.current
    var editingTimestampRecords by remember { mutableStateOf<List<Record>?>(null) }
    var movingDay by remember { mutableStateOf<LocalDate?>(null) }

    var routeEditConsumed by rememberSaveable(targetDate, editMode) { mutableStateOf(false) }

    LaunchedEffect(targetDate, editMode) {
        if (routeEditConsumed) return@LaunchedEffect
        if (editMode && targetDate != null) {
            val day = TimeUtils.getWorkoutLocalDate(targetDate, globalUiState.nightModeHour)
            bottomSheetState.enterDayEditMode(day)
        } else if (targetDate != null) {
            bottomSheetState.exitDayEditMode()
        }
        routeEditConsumed = true
    }

    val effectiveEditingDay = if (!routeEditConsumed && editMode && targetDate != null) {
        TimeUtils.getWorkoutLocalDate(targetDate, globalUiState.nightModeHour)
            .takeUnless { TimeUtils.isFutureWorkoutDay(it, globalUiState.nightModeHour) }
    } else {
        bottomSheetState.editingDay
    }

    BackHandler(enabled = effectiveEditingDay != null && !globalUiState.isOverlayOpen) {
        bottomSheetState.exitDayEditMode()
    }

    val recordListState = rememberRecordListState(
        targetDate = targetDate,
        editingDay = effectiveEditingDay
    )

    Box(modifier = Modifier.fillMaxSize()) {
        ScreenScaffold(
            headerContent = {
                TimelineHeaderBar(
                    editingDay = effectiveEditingDay,
                    onOpenDrawer = onOpenDrawer,
                    onExitEditMode = { bottomSheetState.exitDayEditMode() }
                )
            }
        ) {
            val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            RecordList(
                items = recordListState.uiItems,
                weightUnit = recordListState.weightUnit,
                listState = recordListState.listState,
                hasNewer = recordListState.hasNewer,
                expandedRecordIds = recordListState.expandedRecordIds,
                timestampTokens = recordListState.timestampTokens,
                onShowTimestamp = { recordListState.showTimestampFor(it) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("main_timeline_record_list"),
                extraBottomPadding = bottomSheetState.currentPeekHeightDp.dp + navBarPadding,
                enableAutoHide = true,
                onScrollToTopClick = {
                    scope.launch { recordListState.scrollToTop(null) }
                },
                onUpdateRequest = { recordListState.onUpdateRequest(it) },
                onDeleteRequest = { recordListState.onDeleteRequest(it) },
                onDeleteGroupRequest = { recordListState.onDeleteGroupRequest(it) },
                editingDay = effectiveEditingDay,
                onDateHeaderLongPress = { day ->
                    if (effectiveEditingDay == day) {
                        val hasRecords = recordListState.uiItems.any { item ->
                            item is RecordDisplayItem.DateHeader &&
                                !item.isPlaceholder &&
                                TimeUtils.getWorkoutLocalDate(item.date, globalUiState.nightModeHour) == day
                        }
                        if (hasRecords) {
                            movingDay = day
                        } else {
                            bottomSheetState.exitDayEditMode()
                        }
                    } else {
                        bottomSheetState.enterDayEditMode(day)
                    }
                },
                onTimestampLongPress = { records ->
                    editingTimestampRecords = records
                },
                onTimelineDrop = { result ->
                    recordListState.onTimelineDrop(result)
                }
            )
        }

        HomeBottomSheet(
            modifier = Modifier.fillMaxSize(),
            state = bottomSheetState,
            onNavigateToWorkout = onNavigateToWorkout
        )
    }

    TimelineDateDialogs(
        editingTimestampRecords = editingTimestampRecords,
        movingDay = movingDay,
        rolloverHour = globalUiState.nightModeHour,
        onDismissTimestamp = { editingTimestampRecords = null },
        onConfirmTimestamp = { records, chosenMillis ->
            recordListState.onEditRecordsTimestamp(records, chosenMillis)
            editingTimestampRecords = null
        },
        onDismissMoveDay = { movingDay = null },
        onConfirmMoveDay = { sourceDay, destinationDay, placement ->
            recordListState.onMoveDay(
                sourceDay = sourceDay,
                destinationDay = destinationDay,
                placement = placement,
                onMoved = { bottomSheetState.exitDayEditMode() }
            )
            movingDay = null
        },
        hasDestinationRecords = { day -> recordListState.hasRecordsOnDay(day) }
    )
}

@Composable
private fun TimelineHeaderBar(
    editingDay: LocalDate?,
    onOpenDrawer: () -> Unit,
    onExitEditMode: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        HamburgerMenu(
            onClick = onOpenDrawer,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        DayEditModePill(
            editingDay = editingDay,
            onExit = onExitEditMode,
            modifier = Modifier.align(Alignment.Center)
        )
        TimelineTutorialButton(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
        )
    }
}

@Composable
private fun TimelineDateDialogs(
    editingTimestampRecords: List<Record>?,
    movingDay: LocalDate?,
    rolloverHour: Int,
    onDismissTimestamp: () -> Unit,
    onConfirmTimestamp: (List<Record>, Long) -> Unit,
    onDismissMoveDay: () -> Unit,
    onConfirmMoveDay: (LocalDate, LocalDate, DayMergePlacement) -> Unit,
    hasDestinationRecords: suspend (LocalDate) -> Boolean
) {
    if (!editingTimestampRecords.isNullOrEmpty()) {
        RecordDateTimeDialog(
            show = true,
            initialTimestampMillis = editingTimestampRecords.maxOf { it.date },
            recordCount = editingTimestampRecords.size,
            onDismiss = onDismissTimestamp,
            onConfirm = { chosenMillis -> onConfirmTimestamp(editingTimestampRecords, chosenMillis) }
        )
    }

    if (movingDay != null) {
        MoveDayDialog(
            show = true,
            sourceDay = movingDay,
            rolloverHour = rolloverHour,
            onDismiss = onDismissMoveDay,
            onConfirm = { destDay, placement -> onConfirmMoveDay(movingDay, destDay, placement) },
            hasDestinationRecords = hasDestinationRecords
        )
    }
}

@Composable
private fun DayEditModePill(
    editingDay: LocalDate?,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val rolloverHour = LocalGlobalUiState.current.nightModeHour
    val currentLocale = globalLocalization.appLocale

    AnimatedVisibility(
        visible = editingDay != null,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        val day = editingDay ?: return@AnimatedVisibility
        val displayMillis = remember(day, rolloverHour) {
            val anchor = TimeUtils.getWorkoutDayStartEpochMillis(day, rolloverHour)
            TimeUtils.getWorkoutEpochMillis(anchor, rolloverHour)
        }
        val dateText = remember(displayMillis, currentLocale) {
            globalLocalization.formatDateShort(displayMillis)
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.testTag("day_edit_mode_banner")
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EditCalendar,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(
                    onClick = {
                        HapticEngine.performClick(view.context, scale = 0.4f)
                        onExit()
                    },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("exit_day_edit_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = globalLocalization.labelDone,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
