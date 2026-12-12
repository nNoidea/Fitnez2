package com.nnoidea.fitnez2.ui.screens.monthly

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarDayCell(
    date: LocalDate,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    hasExercises: Boolean,
    exerciseDisplayNames: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFuture: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    cellShape: Shape = RoundedCornerShape(4.dp)
) {
    val canTap = hasExercises && !isFuture
    val canHold = !isFuture && onLongClick != null
    val cellAlpha = when {
        !isCurrentMonth -> 0.25f
        isFuture -> 0.45f
        else -> 1f
    }

    BoxWithConstraints(
        modifier = modifier
            .padding(1.5.dp)
            .clip(cellShape)
            .testTag("monthly_day_$date")
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = cellAlpha))
            .combinedClickable(
                enabled = canTap || canHold,
                onClick = { if (canTap) onClick() },
                onLongClick = if (canHold) {
                    { onLongClick?.invoke() }
                } else {
                    null
                }
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableHeight = maxHeight - 26.dp
        val computedMaxPills = (availableHeight.value / 13).toInt().coerceAtLeast(1)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 0.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            DayNumberBadge(
                dayOfMonth = date.dayOfMonth,
                isCurrentMonth = isCurrentMonth,
                isToday = isToday,
                isFuture = isFuture
            )

            if (hasExercises) {
                Spacer(modifier = Modifier.height(2.dp))
                DayExercisePills(
                    exerciseDisplayNames = exerciseDisplayNames,
                    maxPills = computedMaxPills,
                    isCurrentMonth = isCurrentMonth
                )
            }
        }
    }
}

@Composable
private fun DayNumberBadge(
    dayOfMonth: Int,
    isCurrentMonth: Boolean,
    isToday: Boolean,
    isFuture: Boolean
) {
    val badgeModifier = if (isToday) {
        val pillBgColor = if (isCurrentMonth) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
        }
        Modifier
            .width(28.dp)
            .height(20.dp)
            .background(color = pillBgColor, shape = RoundedCornerShape(10.dp))
    } else {
        Modifier
            .width(28.dp)
            .height(20.dp)
    }

    val textColor = when {
        isToday && isCurrentMonth -> MaterialTheme.colorScheme.onTertiary
        isToday -> lerp(MaterialTheme.colorScheme.onTertiary, Color.Black, 0.4f)
        isFuture -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = if (isCurrentMonth) 0.4f else 0.25f)
        isCurrentMonth -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> lerp(MaterialTheme.colorScheme.onSecondaryContainer, Color.Black, 0.4f)
    }

    Box(modifier = badgeModifier, contentAlignment = Alignment.Center) {
        Text(
            text = dayOfMonth.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.sp,
                lineHeight = 13.sp,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
            ),
            textAlign = TextAlign.Center,
            color = textColor
        )
    }
}

@Composable
private fun DayExercisePills(
    exerciseDisplayNames: List<String>,
    maxPills: Int,
    isCurrentMonth: Boolean
) {
    val pillContainerColor = if (isCurrentMonth) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    }
    val pillContentColor = if (isCurrentMonth) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        lerp(MaterialTheme.colorScheme.onPrimary, Color.Black, 0.4f)
    }
    val displayNames = if (exerciseDisplayNames.size > maxPills) {
        exerciseDisplayNames.take(maxPills - 1) + "..."
    } else {
        exerciseDisplayNames
    }

    displayNames.forEach { name ->
        ExercisePill(
            name = name,
            containerColor = pillContainerColor,
            contentColor = pillContentColor
        )
    }
}

@Composable
private fun ExercisePill(
    name: String,
    containerColor: Color,
    contentColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(13.dp)
            .padding(vertical = 0.5.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(containerColor)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center
        )
    }
}
