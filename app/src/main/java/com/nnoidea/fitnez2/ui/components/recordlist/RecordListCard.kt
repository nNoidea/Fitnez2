package com.nnoidea.fitnez2.ui.components.recordlist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.input.SetsRepsWeightGroup
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.models.RecordWithExercise
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordColoredContent
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContainer
import com.nnoidea.fitnez2.ui.theme.ColorRecordNeutralContent

internal val RecordCardIsLightKey = SemanticsPropertyKey<Boolean>("RecordCardIsLight")

@Composable
fun rememberAnimatedRecordCardShape(
    prevSame: Boolean,
    nextSame: Boolean,
    isLifted: Boolean
): androidx.compose.ui.graphics.Shape {
    val shapeSpec = spring<androidx.compose.ui.unit.Dp>(stiffness = Spring.StiffnessMediumLow)
    val topRadius by animateDpAsState(
        targetValue = if (isLifted || !prevSame) 28.dp else 4.dp,
        animationSpec = shapeSpec,
        label = "RecordCardTopCorner"
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (isLifted || !nextSame) 28.dp else 4.dp,
        animationSpec = shapeSpec,
        label = "RecordCardBottomCorner"
    )
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
}

@Composable
fun RecordCard(
    recordItem: RecordWithExercise,
    timestamp: String?,
    isLight: Boolean,
    showTitle: Boolean,
    weightUnit: String,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
    showTimestamp: Boolean = false,
    isNightOwlTimestamp: Boolean = false,
    showLabels: Boolean = false,
    inputsEnabled: Boolean = true,
    onCardClick: (() -> Unit)? = null,
    onUpdateRequest: ((Record) -> Unit)? = null,
    onTimestampLongPress: (() -> Unit)? = null,
    onTimestampTouchActive: ((Boolean) -> Unit)? = null
) {
    val record = recordItem.record
    val exerciseName = recordItem.exerciseName
    val containerColor by animateColorAsState(
        targetValue = if (isLight) ColorRecordNeutralContainer else ColorRecordColoredContainer,
        animationSpec = tween(durationMillis = 260),
        label = "RecordCardContainerColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isLight) ColorRecordNeutralContent else ColorRecordColoredContent,
        animationSpec = tween(durationMillis = 260),
        label = "RecordCardContentColor"
    )

    val view = LocalView.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("record_card_$exerciseName")
            .semantics { this[RecordCardIsLightKey] = isLight }
            .clip(shape)
            .clickable(enabled = onCardClick != null) { 
                com.nnoidea.fitnez2.ui.components.haptics.HapticEngine.performClick(view.context, scale = 0.4f)
                onCardClick?.invoke()
            },
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .animateContentSize()
                .testTag("record_card")
        ) {
            if (showTitle) {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Unspecified
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp)
                )
            }

            if (showLabels) {
                RecordCardHeaderLabels(
                    showTitle = showTitle,
                    weightUnit = weightUnit,
                    contentColor = contentColor
                )
            }

            Row(
                modifier = Modifier
                    .padding(
                        horizontal = 16.dp,
                        vertical = if (showTitle) 4.dp else 6.dp
                    )
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecordCardTimestamp(
                    recordId = record.id,
                    timestamp = timestamp,
                    visible = showTimestamp && timestamp != null,
                    isNightOwlTimestamp = isNightOwlTimestamp,
                    contentColor = contentColor,
                    onLongPress = onTimestampLongPress,
                    onTouchActive = onTimestampTouchActive,
                    modifier = Modifier.weight(1f)
                )
                
                SetsRepsWeightGroup(
                    sets = record.sets.toString(),
                    reps = record.reps.toString(),
                    weight = record.weight.toString(),
                    weightUnit = weightUnit,
                    showLabels = false,
                    enabled = inputsEnabled,
                    unfocusedContainerColor = contentColor.copy(alpha = 0.12f),
                    unfocusedContentColor = contentColor,
                    focusedContainerColor = contentColor,
                    focusedContentColor = containerColor,
                    modifier = Modifier.weight(3f),
                    onSetsChange = { onUpdateRequest?.invoke(record.copy(sets = it)) },
                    onRepsChange = { onUpdateRequest?.invoke(record.copy(reps = it)) },
                    onWeightChange = { onUpdateRequest?.invoke(record.copy(weight = it)) }
                )
            }
            
        }
    }
}

@Composable
private fun RecordCardTimestamp(
    recordId: String,
    timestamp: String?,
    visible: Boolean,
    isNightOwlTimestamp: Boolean,
    contentColor: Color,
    onLongPress: (() -> Unit)?,
    onTouchActive: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val latestOnLongPress by rememberUpdatedState(onLongPress)
    val latestOnTouchActive by rememberUpdatedState(onTouchActive)

    val longPressModifier = if (visible && onLongPress != null) {
        Modifier
            .testTag("record_timestamp_$recordId")
            .pointerInput(recordId) {
                val touchSlop = viewConfiguration.touchSlop
                val timeoutMs = viewConfiguration.longPressTimeoutMillis
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    latestOnTouchActive?.invoke(true)
                    try {
                        val cancelled = withTimeoutOrNull(timeoutMs) {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                                if (!change.pressed || change.isConsumed) return@withTimeoutOrNull true
                                if ((change.position - down.position).getDistance() > touchSlop) {
                                    return@withTimeoutOrNull true
                                }
                            }
                        }
                        if (cancelled == null) {
                            HapticEngine.performConfirm(view)
                            latestOnLongPress?.invoke()
                            // Consume remaining events until pointer release so card click doesn't trigger.
                            var pointerDown = true
                            while (pointerDown) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                change?.consume()
                                pointerDown = change != null && change.pressed
                            }
                        }
                    } finally {
                        latestOnTouchActive?.invoke(false)
                    }
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(longPressModifier)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isNightOwlTimestamp) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = globalLocalization.labelNightMode,
                        tint = contentColor.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(12.dp)
                            .testTag("night_owl_timestamp_icon")
                    )
                }
                Text(
                    text = timestamp ?: "",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor.copy(alpha = 0.7f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun RecordCardHeaderLabels(
    showTitle: Boolean,
    weightUnit: String,
    contentColor: Color
) {
    Row(
        modifier = Modifier
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (showTitle) 2.dp else 6.dp,
                bottom = 0.dp
            )
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier.weight(3f),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(globalLocalization.labelSets, globalLocalization.labelReps, weightUnit).forEach { label ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
fun RecordCardCollapsed(
    isLight: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val containerColor = if (isLight) ColorRecordNeutralContainer else ColorRecordColoredContainer
    val contentColor = if (isLight) ColorRecordNeutralContent else ColorRecordColoredContent
    val view = LocalView.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .height(10.dp)
            .clickable(enabled = onClick != null) {
                com.nnoidea.fitnez2.ui.components.haptics.HapticEngine.performClick(view.context, scale = 0.3f)
                onClick?.invoke()
            },
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) { }
}
