package com.nnoidea.fitnez2.ui.screens.monthly

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nnoidea.fitnez2.core.TimeUtils
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.ui.common.LocalExerciseService
import com.nnoidea.fitnez2.ui.common.LocalGlobalUiState
import com.nnoidea.fitnez2.ui.common.LocalRecordService
import com.nnoidea.fitnez2.ui.components.HamburgerMenu
import com.nnoidea.fitnez2.ui.components.ScreenScaffold
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.tutorial.MonthlyTutorialButton
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import kotlin.math.abs

private const val INITIAL_PAGER_PAGE = 10000
private const val TOTAL_PAGER_PAGES = 20000

@Composable
fun MonthlyScreen(
    onOpenDrawer: () -> Unit,
    onNavigateToTimelineDate: ((Long) -> Unit)? = null,
    onEditTimelineDate: ((Long) -> Unit)? = null
) {
    val haptics = HapticEngine.current
    val exerciseService = LocalExerciseService.current
    val recordService = LocalRecordService.current
    val globalUiState = LocalGlobalUiState.current

    val exercises by exerciseService.getAllExercisesFlow().collectAsState(initial = emptyList())
    val exerciseMap = remember(exercises) { exercises.associate { it.id to it.name } }

    val pagerState = rememberPagerState(initialPage = INITIAL_PAGER_PAGE) { TOTAL_PAGER_PAGES }
    var pagerScrollEnabled by remember { mutableStateOf(true) }

    val currentMonthStart = remember(pagerState.currentPage) {
        LocalDate.now().withDayOfMonth(1).plusMonths((pagerState.currentPage - INITIAL_PAGER_PAGE).toLong())
    }
    val (windowStartMillis, windowEndMillis) = remember(currentMonthStart) {
        monthWindowMillis(currentMonthStart)
    }

    val records by remember(windowStartMillis, windowEndMillis) {
        recordService.getRecordsByDateRangeFlow(windowStartMillis, windowEndMillis)
    }.collectAsState(initial = emptyList())

    val rolloverHour = globalUiState.nightModeHour
    val recordsByDay = remember(records, rolloverHour) {
        records.groupBy { TimeUtils.getWorkoutLocalDate(it.date, rolloverHour) }
    }
    val todayWorkoutDate = remember(globalUiState.midnightTransitionTimestamp, rolloverHour) {
        TimeUtils.getWorkoutLocalDate(System.currentTimeMillis(), rolloverHour)
    }

    val monthYearLabel = remember(currentMonthStart, globalLocalization.appLocale) {
        currentMonthStart.format(DateTimeFormatter.ofPattern("MMMM yyyy", globalLocalization.appLocale))
    }
    val weekdayHeaders = remember(globalLocalization.appLocale) {
        (1..7).map {
            DayOfWeek.of(it).getDisplayName(TextStyle.SHORT, globalLocalization.appLocale).uppercase()
        }
    }

    ScreenScaffold(
        headerContent = {
            HamburgerMenu(onClick = onOpenDrawer)
            val style = MaterialTheme.typography.headlineMedium
            Text(
                text = monthYearLabel,
                style = style,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(maxFontSize = style.fontSize),
                overflow = TextOverflow.MiddleEllipsis
            )
        },
        actions = {
            // Keep the button's animation scope alive until the pager finishes snapping.
            if (pagerState.settledPage != INITIAL_PAGER_PAGE) {
                CurrentMonthActionButton(pagerState = pagerState)
            }
            MonthlyTutorialButton(modifier = Modifier.padding(end = 12.dp))
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 16.dp, bottom = 24.dp)
                ) {
                    WeekdayHeaderRow(weekdayHeaders = weekdayHeaders)

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .drawerEdgeSwipeGuard { enabled -> pagerScrollEnabled = enabled },
                        pageSpacing = 16.dp,
                        userScrollEnabled = pagerScrollEnabled
                    ) { page ->
                        val pageMonthStart = remember(page) {
                            LocalDate.now().withDayOfMonth(1).plusMonths((page - INITIAL_PAGER_PAGE).toLong())
                        }
                        MonthCalendarPage(
                            pageMonthStart = pageMonthStart,
                            todayWorkoutDate = todayWorkoutDate,
                            recordsByDay = recordsByDay,
                            exerciseMap = exerciseMap,
                            onDayClick = { day ->
                                haptics.tap()
                                val epochMillis = TimeUtils.getWorkoutDayStartEpochMillis(day, rolloverHour)
                                onNavigateToTimelineDate?.invoke(epochMillis)
                            },
                            onDayLongClick = { day ->
                                if (!day.isAfter(todayWorkoutDate)) {
                                    val epochMillis = TimeUtils.getWorkoutDayStartEpochMillis(day, rolloverHour)
                                    onEditTimelineDate?.invoke(epochMillis)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentMonthActionButton(pagerState: PagerState) {
    val haptics = HapticEngine.current
    val coroutineScope = rememberCoroutineScope()

    IconButton(
        onClick = {
            haptics.tap()
            coroutineScope.launch {
                val diff = abs(pagerState.currentPage - INITIAL_PAGER_PAGE)
                if (diff > 1) {
                    val adjacentPage = if (pagerState.currentPage > INITIAL_PAGER_PAGE) {
                        INITIAL_PAGER_PAGE + 1
                    } else {
                        INITIAL_PAGER_PAGE - 1
                    }
                    pagerState.scrollToPage(adjacentPage)
                }
                pagerState.animateScrollToPage(INITIAL_PAGER_PAGE)
            }
        },
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Today,
            contentDescription = globalLocalization.labelGoToCurrentMonth,
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun WeekdayHeaderRow(weekdayHeaders: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        weekdayHeaders.forEach { header ->
            Text(
                text = header,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun MonthCalendarPage(
    pageMonthStart: LocalDate,
    todayWorkoutDate: LocalDate,
    recordsByDay: Map<LocalDate, List<Record>>,
    exerciseMap: Map<String, String>,
    onDayClick: (LocalDate) -> Unit,
    onDayLongClick: (LocalDate) -> Unit
) {
    val pageGridDays = remember(pageMonthStart) { buildMonthGridDays(pageMonthStart) }
    val rows = remember(pageGridDays) { pageGridDays.chunked(7) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        rows.forEachIndexed { rowIndex, week ->
            CalendarWeekRow(
                rowIndex = rowIndex,
                week = week,
                pageMonthStart = pageMonthStart,
                todayWorkoutDate = todayWorkoutDate,
                recordsByDay = recordsByDay,
                exerciseMap = exerciseMap,
                onDayClick = onDayClick,
                onDayLongClick = onDayLongClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun CalendarWeekRow(
    rowIndex: Int,
    week: List<LocalDate>,
    pageMonthStart: LocalDate,
    todayWorkoutDate: LocalDate,
    recordsByDay: Map<LocalDate, List<Record>>,
    exerciseMap: Map<String, String>,
    onDayClick: (LocalDate) -> Unit,
    onDayLongClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        week.forEachIndexed { colIndex, day ->
            val gridIndex = (rowIndex * 7) + colIndex
            val isCurrentMonth = (day.month == pageMonthStart.month) && (day.year == pageMonthStart.year)
            val isToday = day.isEqual(todayWorkoutDate)
            val isFuture = day.isAfter(todayWorkoutDate)
            val dayRecords = recordsByDay[day] ?: emptyList()
            val dayExerciseNames = remember(dayRecords, exerciseMap) {
                extractDayExerciseNames(dayRecords, exerciseMap)
            }
            val cellShape = remember(gridIndex) { calendarCellShape(gridIndex) }

            CalendarDayCell(
                date = day,
                isCurrentMonth = isCurrentMonth,
                isToday = isToday,
                isFuture = isFuture,
                hasExercises = dayRecords.isNotEmpty(),
                exerciseDisplayNames = dayExerciseNames,
                onClick = { onDayClick(day) },
                onLongClick = if (!isFuture) {
                    { onDayLongClick(day) }
                } else {
                    null
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                cellShape = cellShape
            )
        }
    }
}

private fun Modifier.drawerEdgeSwipeGuard(onPagerScrollEnabledChanged: (Boolean) -> Unit): Modifier {
    return pointerInput(Unit) {
        awaitPointerEventScope {
            val edgeThreshold = 40.dp.toPx()
            while (true) {
                val event = awaitPointerEvent()
                val firstChange = event.changes.firstOrNull() ?: continue
                if (firstChange.pressed && firstChange.position.x < edgeThreshold) {
                    onPagerScrollEnabledChanged(false)
                } else if (!firstChange.pressed || event.changes.none { it.pressed }) {
                    onPagerScrollEnabledChanged(true)
                }
            }
        }
    }
}
