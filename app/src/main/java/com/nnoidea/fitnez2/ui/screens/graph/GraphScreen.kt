package com.nnoidea.fitnez2.ui.screens.graph

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.ScreenScaffold
import com.nnoidea.fitnez2.ui.components.bottomsheet.PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP
import com.nnoidea.fitnez2.ui.components.dialog.RadioSelectionDialog
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.tutorial.GraphTutorialButton
import com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheet
import com.nnoidea.fitnez2.ui.screens.timeline.HomeBottomSheetState
import com.nnoidea.fitnez2.ui.screens.timeline.rememberHomeBottomSheetState
import com.nnoidea.fitnez2.ui.theme.adaptiveGold
import com.nnoidea.fitnez2.ui.theme.adaptiveGreen
import com.nnoidea.fitnez2.ui.theme.adaptiveRed
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DirectionalTrendingArrow(
    direction: ArrowDirection,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeW = 3.5.dp.toPx()
        val wingLen = 10.dp.toPx()
        val wingAngle = 0.62f

        val startX = 2.dp.toPx()
        val endX = size.width - 2.dp.toPx()

        val (startY, endY) = when (direction) {
            ArrowDirection.NEUTRAL -> Pair(size.height / 2f, size.height / 2f)
            ArrowDirection.DOWN -> Pair(4.dp.toPx(), size.height - 4.dp.toPx())
            ArrowDirection.UP -> Pair(size.height - 4.dp.toPx(), 4.dp.toPx())
        }

        drawLine(
            color = color,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        val angle = atan2(endY - startY, endX - startX)
        val wing1X = endX - wingLen * cos(angle - wingAngle)
        val wing1Y = endY - wingLen * sin(angle - wingAngle)
        val wing2X = endX - wingLen * cos(angle + wingAngle)
        val wing2Y = endY - wingLen * sin(angle + wingAngle)

        drawLine(
            color = color,
            start = Offset(endX, endY),
            end = Offset(wing1X, wing1Y),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(endX, endY),
            end = Offset(wing2X, wing2Y),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun GraphScreen(
    onOpenDrawer: () -> Unit,
    bottomSheetState: HomeBottomSheetState = rememberHomeBottomSheetState()
) {
    val state = rememberGraphState(bottomSheetState = bottomSheetState)
    val view = LocalView.current

    val allDays = remember(state.records, state.nightModeHour) { state.allDays }
    val displayBars = remember(allDays, state.selectedRange, state.compareMetric) {
        state.computeDisplayBars(allDays)
    }
    val comparison = remember(displayBars, allDays) { state.computeComparison(displayBars, allDays) }
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        ScreenScaffold(
            onOpenDrawer = onOpenDrawer,
            actions = {
                GraphTutorialButton(modifier = Modifier.padding(end = 12.dp))
            }
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(28.dp)
            ) {
                if (state.exercises.isEmpty()) {
                    EmptyPlaceholder(message = globalLocalization.labelNoExercises)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroProgressCard(
                            allDays = allDays,
                            comparison = comparison,
                            compareMetric = state.compareMetric,
                            weightUnit = state.weightUnit
                        )

                        ChartSectionCard(
                            allDays = allDays,
                            displayBars = displayBars,
                            weightUnit = state.weightUnit
                        )

                        RangeSelectorRow(
                            selectedRange = state.selectedRange,
                            onSelectRange = { range ->
                                HapticEngine.performClockTick(view)
                                state.selectRange(range)
                            }
                        )

                        Row(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.weight(1f))
                            MetricPickerCard(
                                modifier = Modifier.weight(1f),
                                metricLabel = state.compareMetric.label(),
                                onClick = {
                                    HapticEngine.performKeyboardTap(view)
                                    state.showMetricDialog = true
                                }
                            )
                        }

                        Spacer(
                            modifier = Modifier.height(
                                PREDICTIVE_BOTTOM_SHEET_PEEK_HEIGHT_DP.dp + navBarPadding + 16.dp
                            )
                        )
                    }
                }
            }
        }

        HomeBottomSheet(
            modifier = Modifier.fillMaxSize(),
            state = bottomSheetState,
            showWorkouts = false
        )
    }

    RadioSelectionDialog(
        show = state.showMetricDialog,
        title = globalLocalization.labelCompareBy,
        options = CompareMetric.entries,
        selectedValue = state.compareMetric,
        onValueSelected = { state.selectMetric(it) },
        onDismissRequest = { state.showMetricDialog = false },
        labelProvider = { it.label() }
    )
}

@Composable
private fun HeroProgressCard(
    allDays: List<DaySession>,
    comparison: MetricComparison?,
    compareMetric: CompareMetric,
    weightUnit: String
) {
    val heroBg = MaterialTheme.colorScheme.primaryContainer
    val delta = comparison?.delta
    val targetDeltaColor = when {
        allDays.size <= 1 -> MaterialTheme.colorScheme.onPrimaryContainer
        delta != null && delta > 0.0 -> adaptiveGreen(heroBg)
        delta != null && delta < 0.0 -> adaptiveRed(heroBg)
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val deltaColor by animateColorAsState(
        targetValue = targetDeltaColor,
        animationSpec = tween(durationMillis = 220),
        label = "GraphHeroDeltaColor"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .testTag("graph_hero_progress_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = heroBg,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        AnimatedContent(
            targetState = Triple(allDays.isEmpty(), allDays.lastOrNull()?.let { compareMetric.select(it) }, comparison),
            transitionSpec = {
                fadeIn(tween(200, easing = FastOutSlowInEasing))
                    .togetherWith(fadeOut(tween(140)))
            },
            contentAlignment = Alignment.CenterStart,
            label = "GraphHeroProgressTransition",
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) { (isEmpty, latestVal, activeComparison) ->
            when {
                isEmpty -> HeroEmptyText()
                activeComparison == null && latestVal != null -> HeroSingleValueRow(
                    valueText = formatMaxTwoDecimals(latestVal),
                    weightUnit = weightUnit
                )
                activeComparison != null -> HeroComparisonContent(
                    comparison = activeComparison,
                    weightUnit = weightUnit,
                    deltaColor = deltaColor
                )
                else -> HeroEmptyText()
            }
        }
    }
}

@Composable
private fun HeroEmptyText() {
    Text(
        text = "--",
        style = MaterialTheme.typography.displayLarge.copy(
            fontSize = 58.sp,
            lineHeight = 58.sp,
            fontWeight = FontWeight.Black
        ),
        color = MaterialTheme.colorScheme.onPrimaryContainer
    )
}

@Composable
private fun HeroSingleValueRow(valueText: String, weightUnit: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = valueText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 58.sp,
                lineHeight = 58.sp,
                fontWeight = FontWeight.Black
            ),
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = weightUnit,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }
}

@Composable
private fun HeroComparisonContent(
    comparison: MetricComparison,
    weightUnit: String,
    deltaColor: Color
) {
    val initialStr = formatMaxTwoDecimals(comparison.initial)
    val latestStr = formatMaxTwoDecimals(comparison.latest)
    val maxNumLength = maxOf(initialStr.length, latestStr.length)
    val heroFontSize = when {
        maxNumLength <= 3 -> 56.sp
        maxNumLength == 4 -> 48.sp
        maxNumLength == 5 -> 38.sp
        else -> 32.sp
    }
    val heroStyle = MaterialTheme.typography.displayLarge.copy(
        fontSize = heroFontSize,
        lineHeight = heroFontSize,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.5).sp
    )
    val deltaText = formatDeltaText(comparison.delta)
    val percentText = formatPercentText(comparison.percent)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.height(58.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = initialStr,
                style = heroStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false
            )
            DirectionalTrendingArrow(
                direction = calculateArrowDirection(comparison.delta),
                color = deltaColor,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .size(width = 44.dp, height = 36.dp)
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = latestStr,
                    style = heroStyle,
                    color = deltaColor,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = weightUnit,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.padding(bottom = 6.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "$deltaText$weightUnit",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = deltaColor,
                maxLines = 1
            )
            if (percentText.isNotEmpty()) {
                Text(
                    text = "($percentText)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = deltaColor,
                    maxLines = 1
                )
            }
        }
    }
}

private fun formatDeltaText(delta: Double): String = when {
    delta > 0.0 -> "+${formatMaxTwoDecimals(delta)}"
    delta < 0.0 -> formatMaxTwoDecimals(delta)
    else -> "0"
}

private fun formatPercentText(percent: Double?): String = when {
    percent == null -> ""
    percent > 0.0 -> "+${formatMaxTwoDecimals(percent)}%"
    percent < 0.0 -> "${formatMaxTwoDecimals(percent)}%"
    else -> "0%"
}

@Composable
private fun ChartSectionCard(
    allDays: List<DaySession>,
    displayBars: List<SessionPoint>,
    weightUnit: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            if (allDays.isEmpty()) {
                EmptyPlaceholder(message = globalLocalization.labelNoDataForExercise)
            } else {
                BatteryStyleChart(
                    sessions = displayBars,
                    weightUnit = weightUnit,
                    plotValue = { it.rightValue },
                    primaryColor = MaterialTheme.colorScheme.primary,
                    gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    barTonalColor = MaterialTheme.colorScheme.secondaryContainer,
                    prColor = adaptiveGold(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            }
        }
    }
}

@Composable
private fun RangeSelectorRow(
    selectedRange: SessionRange,
    onSelectRange: (SessionRange) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        val ranges = SessionRange.entries
        val colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary
        )
        ranges.forEachIndexed { index, range ->
            val isSelected = selectedRange == range
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                ranges.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = isSelected,
                onCheckedChange = { onSelectRange(range) },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shapes = shapes,
                colors = colors
            ) {
                Text(
                    text = range.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun MetricPickerCard(
    modifier: Modifier = Modifier,
    metricLabel: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.testTag("metric_picker_card"),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = metricLabel,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyPlaceholder(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}
