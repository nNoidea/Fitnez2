package com.nnoidea.fitnez2.ui.screens.graph

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.nnoidea.fitnez2.core.localization.globalLocalization
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.core.content.res.ResourcesCompat
import com.nnoidea.fitnez2.R
import com.nnoidea.fitnez2.ui.theme.GoogleSansFlexRounded
import com.nnoidea.fitnez2.ui.theme.adaptiveGold

/** Variable-font axis matching the theme: fully rounded, weight comes from the typeface. */
private const val ROUNDED_VARIATION = "'ROND' 100"

private class ChartPaintSet(
    val labelNormal: android.graphics.Paint,
    val labelBold: android.graphics.Paint,
    val dateAxis: android.graphics.Paint
)

@Composable
private fun rememberChartPaintSet(
    roundedTypeface: android.graphics.Typeface?,
    textSizePx: Float
): ChartPaintSet = remember(roundedTypeface, textSizePx) {
    val normalTypeface = roundedTypeface ?: android.graphics.Typeface.DEFAULT
    val boldTypeface = roundedTypeface?.let {
        android.graphics.Typeface.create(it, android.graphics.Typeface.BOLD)
    } ?: android.graphics.Typeface.DEFAULT_BOLD

    fun createPaint(
        tf: android.graphics.Typeface,
        align: android.graphics.Paint.Align
    ) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = textSizePx
        textAlign = align
        typeface = tf
        if (roundedTypeface != null) fontVariationSettings = ROUNDED_VARIATION
    }

    ChartPaintSet(
        labelNormal = createPaint(normalTypeface, android.graphics.Paint.Align.CENTER),
        labelBold = createPaint(boldTypeface, android.graphics.Paint.Align.CENTER),
        dateAxis = createPaint(normalTypeface, android.graphics.Paint.Align.LEFT)
    )
}

internal data class CachedLabelPill(
    val text: String,
    val isMax: Boolean,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val baselineY: Float
)

internal data class CachedDateTick(
    val x: Float,
    val label: String,
    val align: android.graphics.Paint.Align
)

internal data class ChartBarGeometry(
    val x0: Float,
    val x1: Float,
    val yL: Float,
    val yR: Float,
    val isLatest: Boolean,
    val leftRounding: Float = 1f,
    val rightRounding: Float = 1f
)

@Stable
private class ChartMorphState(
    initialSessions: List<SessionPoint>
) {
    var fromSessions by mutableStateOf(initialSessions)
    var toSessions by mutableStateOf(initialSessions)
    val progressAnim = Animatable(1f)
    val isMorphing: Boolean by derivedStateOf { progressAnim.value < 1f }
}

internal data class ChartFrameLayout(
    val sessions: List<SessionPoint>,
    val corners: List<Double>,
    val labelVals: List<Double>,
    val yMap: Map<Double, Float>,
    val slotWidth: Float,
    val gap: Float,
    val bars: List<ChartBarGeometry>,
    val labelPills: List<CachedLabelPill>,
    val dateTicks: List<CachedDateTick>
)

internal class ChartFrameCache {
    private var cachedSessions: List<SessionPoint>? = null
    private var cachedWidth: Float = -1f
    private var cachedHeight: Float = -1f
    private var cachedLayout: ChartFrameLayout? = null

    fun getOrBuild(
        sessions: List<SessionPoint>,
        width: Float,
        height: Float,
        builder: () -> ChartFrameLayout
    ): ChartFrameLayout {
        val existing = cachedLayout
        val sizeMatches = cachedWidth == width && cachedHeight == height
        if (existing != null && sizeMatches && cachedSessions == sessions) {
            return existing
        }
        return builder().also {
            cachedSessions = sessions
            cachedWidth = width
            cachedHeight = height
            cachedLayout = it
        }
    }
}

private fun DrawScope.buildChartFrameLayout(
    sessions: List<SessionPoint>,
    paddingLeft: Float,
    paddingRight: Float,
    paddingTop: Float,
    barBottom: Float,
    stubHeight: Float,
    chartWidth: Float,
    maxGapPx: Float,
    minLabelGapPx: Float,
    paints: ChartPaintSet,
    dateFormatter: DateTimeFormatter
): ChartFrameLayout {
    val corners = silhouetteCornerValues(sessions)
    val labelVals = heightLabelValues(corners)
    val baselineY = barBottom - stubHeight
    val yMap = computeNonOverlappingY(
        distinctValues = labelVals,
        yTop = paddingTop,
        yBottom = baselineY,
        minGapPx = minLabelGapPx
    )
    val slotWidth = chartWidth / sessions.size
    val gap = maxGapPx.coerceAtMost(slotWidth * 0.16f)
    val bars = sessions.mapIndexed { index, session ->
        ChartBarGeometry(
            x0 = paddingLeft + index * slotWidth + gap / 2f,
            x1 = paddingLeft + (index + 1) * slotWidth - gap / 2f,
            yL = yMap[resolveCanonicalValue(session.leftValue, labelVals)] ?: baselineY,
            yR = yMap[resolveCanonicalValue(session.rightValue, labelVals)] ?: baselineY,
            isLatest = session.isLatest
        )
    }
    val labelPills = buildCachedLabelPills(
        sessions = sessions,
        corners = corners,
        labelVals = labelVals,
        yMap = yMap,
        baselineY = baselineY,
        paddingLeft = paddingLeft,
        paddingRight = paddingRight,
        slotWidth = slotWidth,
        gap = gap,
        paints = paints
    )
    val dateTicks = buildCachedDateTicks(
        sessions = sessions,
        paddingLeft = paddingLeft,
        slotWidth = slotWidth,
        gap = gap,
        dateFormatter = dateFormatter
    )
    return ChartFrameLayout(
        sessions = sessions,
        corners = corners,
        labelVals = labelVals,
        yMap = yMap,
        slotWidth = slotWidth,
        gap = gap,
        bars = bars,
        labelPills = labelPills,
        dateTicks = dateTicks
    )
}

private fun DrawScope.buildCachedLabelPills(
    sessions: List<SessionPoint>,
    corners: List<Double>,
    labelVals: List<Double>,
    yMap: Map<Double, Float>,
    baselineY: Float,
    paddingLeft: Float,
    paddingRight: Float,
    slotWidth: Float,
    gap: Float,
    paints: ChartPaintSet
): List<CachedLabelPill> {
    val maxLabelVal = labelVals.maxOrNull()
    val hasDistinctPeak = maxLabelVal != null && corners.min() < corners.max()
    val liftGap = 10.dp.toPx()
    val paddingH = 5.dp.toPx()
    val paddingV = 2.dp.toPx()
    val maxRight = size.width - paddingRight

    return collapseConsecutiveLabels(
        cornerLabelPositions(sessions, paddingLeft, slotWidth, gap).map { corner ->
            corner.copy(value = resolveCanonicalValue(corner.value, labelVals))
        }
    ).map { corner ->
        val canonical = corner.value
        val y = yMap[canonical] ?: baselineY
        val text = formatMaxTwoDecimals(canonical)
        val isMax = hasDistinctPeak && (canonical == maxLabelVal)
        val paint = if (isMax) paints.labelBold else paints.labelNormal
        val fm = paint.fontMetrics
        val pill = centeredLabelPillRect(
            textWidth = paint.measureText(text),
            ascent = fm.ascent,
            descent = fm.descent,
            centerX = corner.x,
            lineY = y,
            liftGap = liftGap,
            paddingH = paddingH,
            paddingV = paddingV,
            minLeft = paddingLeft,
            maxRight = maxRight
        )
        CachedLabelPill(
            text = text,
            isMax = isMax,
            left = pill.left,
            top = pill.top,
            right = pill.right,
            bottom = pill.bottom,
            baselineY = pill.bottom - paddingV - fm.descent
        )
    }
}

private fun buildCachedDateTicks(
    sessions: List<SessionPoint>,
    paddingLeft: Float,
    slotWidth: Float,
    gap: Float,
    dateFormatter: DateTimeFormatter
): List<CachedDateTick> {
    val zone = ZoneId.systemDefault()
    fun fmt(ts: Long) = dateFormatter.format(Instant.ofEpochMilli(ts).atZone(zone))
    return if (sessions.size == 1 && sessions[0].startDate == sessions[0].date) {
        listOf(CachedDateTick(paddingLeft + slotWidth / 2f, fmt(sessions[0].date), android.graphics.Paint.Align.CENTER))
    } else {
        buildList(sessions.size + 1) {
            add(CachedDateTick(paddingLeft + gap / 2f, fmt(sessions.first().startDate), android.graphics.Paint.Align.LEFT))
            for (i in 1 until sessions.size) {
                add(CachedDateTick(paddingLeft + i * slotWidth, fmt(sessions[i].startDate), android.graphics.Paint.Align.CENTER))
            }
            add(
                CachedDateTick(
                    x = paddingLeft + sessions.size * slotWidth - gap / 2f,
                    label = fmt(sessions.last().date),
                    align = android.graphics.Paint.Align.RIGHT
                )
            )
        }
    }
}

private fun DrawScope.drawYLabelPills(
    pills: List<CachedLabelPill>,
    prColor: Color,
    labelPillColor: Color,
    onLabelPillColor: Color,
    paints: ChartPaintSet,
    alpha: Float
) {
    if (alpha <= 0.02f || pills.isEmpty()) return
    val maxBg = prColor.copy(alpha = alpha)
    val normalBg = labelPillColor.copy(alpha = alpha)
    val maxTextArgb = Color(0xFF1C1B1F).copy(alpha = alpha).toArgb()
    val normalTextArgb = onLabelPillColor.copy(alpha = alpha).toArgb()
    paints.labelBold.color = maxTextArgb
    paints.labelNormal.color = normalTextArgb

    pills.forEach { pill ->
        val pillH = pill.bottom - pill.top
        drawRoundRect(
            color = if (pill.isMax) maxBg else normalBg,
            topLeft = Offset(pill.left, pill.top),
            size = Size(pill.right - pill.left, pillH),
            cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
        )
        drawContext.canvas.nativeCanvas.drawText(
            pill.text,
            (pill.left + pill.right) / 2f,
            pill.baselineY,
            if (pill.isMax) paints.labelBold else paints.labelNormal
        )
    }
}

internal fun sampleMorphBar(
    bars: List<ChartBarGeometry>,
    slotIndex: Int,
    totalSlots: Int
): ChartBarGeometry {
    if (bars.size == totalSlots) return bars[slotIndex]
    // Give each bar a whole run of slots, then subdivide its entire width.
    // Fractional runs would lose the beginning of the next bar at each crossing.
    val sourceIdx = slotIndex * bars.size / totalSlots
    val bar = bars[sourceIdx]
    fun firstSlot(index: Int) = (index * totalSlots + bars.size - 1) / bars.size
    val start = firstSlot(sourceIdx)
    val end = firstSlot(sourceIdx + 1)
    val localStart = (slotIndex - start).toFloat() / (end - start)
    val localEnd = (slotIndex + 1 - start).toFloat() / (end - start)
    return ChartBarGeometry(
        x0 = lerp(bar.x0, bar.x1, localStart),
        x1 = lerp(bar.x0, bar.x1, localEnd),
        yL = lerp(bar.yL, bar.yR, localStart),
        yR = lerp(bar.yL, bar.yR, localEnd),
        isLatest = bar.isLatest,
        leftRounding = if (slotIndex == start) 1f else 0f,
        rightRounding = if (slotIndex + 1 == end) 1f else 0f
    )
}

internal fun interpolateChartBars(
    from: List<ChartBarGeometry>,
    to: List<ChartBarGeometry>,
    progress: Float
): List<Pair<ChartBarGeometry, Pair<Boolean, Boolean>>> {
    if (to.isEmpty()) return emptyList()
    if (from.isEmpty() || progress >= 1f) return to.map { it to (it.isLatest to it.isLatest) }
    if (progress <= 0f) return from.map { it to (it.isLatest to it.isLatest) }
    val count = maxOf(from.size, to.size)
    return List(count) { idx ->
        val src = sampleMorphBar(from, idx, count)
        val dst = sampleMorphBar(to, idx, count)
        val morphed = ChartBarGeometry(
            x0 = lerp(src.x0, dst.x0, progress),
            x1 = lerp(src.x1, dst.x1, progress),
            yL = lerp(src.yL, dst.yL, progress),
            yR = lerp(src.yR, dst.yR, progress),
            isLatest = dst.isLatest,
            leftRounding = lerp(src.leftRounding, dst.leftRounding, progress),
            rightRounding = lerp(src.rightRounding, dst.rightRounding, progress)
        )
        morphed to (src.isLatest to dst.isLatest)
    }
}

@Composable
private fun rememberChartMorphState(sessions: List<SessionPoint>): ChartMorphState {
    val state = remember { ChartMorphState(sessions) }

    LaunchedEffect(sessions) {
        if (sessions != state.toSessions) {
            state.fromSessions = state.toSessions
            state.progressAnim.snapTo(0f)
            state.toSessions = sessions
            state.progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
    }
    return state
}

@Composable
fun BatteryStyleChart(
    sessions: List<SessionPoint>,
    weightUnit: String,
    primaryColor: Color,
    gridColor: Color,
    textColor: Color,
    barTonalColor: Color,
    modifier: Modifier = Modifier,
    plotValue: (SessionPoint) -> Double = { it.rightValue },
    prColor: Color = adaptiveGold(MaterialTheme.colorScheme.surfaceContainer),
) {
    val haptics = HapticEngine.current
    var selectedIndex by remember(sessions) { mutableStateOf<Int?>(null) }
    var touchX by remember { mutableFloatStateOf(0f) }
    val morph = rememberChartMorphState(sessions)
    val activeSessions = morph.toSessions

    val dateFormatter = remember { DateTimeFormatter.ofPattern("d/M", Locale.getDefault()) }
    val fullDateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()) }
    val labelPillColor = MaterialTheme.colorScheme.tertiaryContainer
    val onLabelPillColor = MaterialTheme.colorScheme.onTertiaryContainer
    // Same binary choice as the theme: rounded font or system default.
    val context = LocalContext.current
    val density = LocalDensity.current
    val useRoundedFont = MaterialTheme.typography.bodyLarge.fontFamily == GoogleSansFlexRounded
    val roundedTypeface = remember(useRoundedFont) {
        if (useRoundedFont) ResourcesCompat.getFont(context, R.font.google_sans_flex) else null
    }
    val textSizePx = with(density) { 10.sp.toPx() }
    val paints = rememberChartPaintSet(roundedTypeface = roundedTypeface, textSizePx = textSizePx)
    val fromCache = remember(paints, dateFormatter) { ChartFrameCache() }
    val toCache = remember(paints, dateFormatter) { ChartFrameCache() }
    val barPath = remember { Path() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalWidth = maxWidth

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(activeSessions) {
                    detectTapGestures(onPress = {
                        selectedIndex = null
                        touchX = 0f
                    })
                }
                .pointerInput(activeSessions) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset -> touchX = offset.x },
                        onDrag = { change, _ ->
                            change.consume()
                            touchX = change.position.x
                        },
                        onDragEnd = {
                            selectedIndex = null
                            touchX = 0f
                        },
                        onDragCancel = {
                            selectedIndex = null
                            touchX = 0f
                        }
                    )
                }
        ) {
            if (activeSessions.isEmpty()) return@Canvas
            drawBatteryChartFrame(
                activeSessions = activeSessions,
                morph = morph,
                fromCache = fromCache,
                toCache = toCache,
                paints = paints,
                dateFormatter = dateFormatter,
                barPath = barPath,
                touchX = touchX,
                selectedIndex = selectedIndex,
                onHoveredIndexChanged = { hovered ->
                    selectedIndex = hovered
                    haptics.tick()
                },
                primaryColor = primaryColor,
                gridColor = gridColor,
                textColor = textColor,
                barTonalColor = barTonalColor,
                prColor = prColor,
                labelPillColor = labelPillColor,
                onLabelPillColor = onLabelPillColor
            )
        }

        selectedIndex?.takeIf { it in activeSessions.indices && !morph.isMorphing }?.let { index ->
            ChartScrubTooltip(
                session = activeSessions[index],
                index = index,
                sessionCount = activeSessions.size,
                totalWidth = totalWidth,
                weightUnit = weightUnit,
                plotValue = plotValue,
                fullDateFormatter = fullDateFormatter
            )
        }
    }
}

private fun DrawScope.drawBatteryChartFrame(
    activeSessions: List<SessionPoint>,
    morph: ChartMorphState,
    fromCache: ChartFrameCache,
    toCache: ChartFrameCache,
    paints: ChartPaintSet,
    dateFormatter: DateTimeFormatter,
    barPath: Path,
    touchX: Float,
    selectedIndex: Int?,
    onHoveredIndexChanged: (Int) -> Unit,
    primaryColor: Color,
    gridColor: Color,
    textColor: Color,
    barTonalColor: Color,
    prColor: Color,
    labelPillColor: Color,
    onLabelPillColor: Color
) {
    val progress = morph.progressAnim.value
    val paddingLeft = 8.dp.toPx()
    val paddingRight = 8.dp.toPx()
    val paddingTop = 28.dp.toPx()
    val paddingBottom = 32.dp.toPx()
    val chartWidth = size.width - paddingLeft - paddingRight
    val barBottom = paddingTop + (size.height - paddingTop - paddingBottom)
    val stubHeight = 10.dp.toPx()
    val maxGapPx = 4.dp.toPx()
    val minLabelGapPx = 18.dp.toPx()

    val toFrame = toCache.getOrBuild(activeSessions, size.width, size.height) {
        buildChartFrameLayout(
            activeSessions, paddingLeft, paddingRight, paddingTop, barBottom,
            stubHeight, chartWidth, maxGapPx, minLabelGapPx, paints, dateFormatter
        )
    }
    val fromFrame = if (progress < 1f && morph.fromSessions.isNotEmpty()) {
        fromCache.getOrBuild(morph.fromSessions, size.width, size.height) {
            buildChartFrameLayout(
                morph.fromSessions, paddingLeft, paddingRight, paddingTop, barBottom,
                stubHeight, chartWidth, maxGapPx, minLabelGapPx, paints, dateFormatter
            )
        }
    } else {
        null
    }

    if (progress >= 1f && touchX >= paddingLeft && touchX <= size.width - paddingRight) {
        val hovered = ((touchX - paddingLeft) / toFrame.slotWidth).toInt().coerceIn(0, activeSessions.lastIndex)
        if (selectedIndex != hovered) onHoveredIndexChanged(hovered)
    }

    val fromAlpha = if (fromFrame != null) (1f - progress * 2.2f).coerceIn(0f, 1f) else 0f
    val toAlpha = if (fromFrame != null) ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f) else 1f

    drawMorphedGridlines(
        fromFrame, fromAlpha, toFrame, toAlpha,
        paddingLeft, size.width - paddingRight, barBottom - stubHeight, gridColor
    )

    drawMorphedBars(
        fromBars = fromFrame?.bars.orEmpty(),
        toBars = toFrame.bars,
        progress = progress,
        barBottom = barBottom,
        cornerRadius = 6.dp.toPx(),
        selectedIndex = if (progress >= 1f) selectedIndex else null,
        primaryColor = primaryColor,
        barTonalColor = barTonalColor,
        reusablePath = barPath
    )

    drawChartAnnotations(
        frame = fromFrame,
        alpha = fromAlpha,
        barBottom = barBottom,
        prColor = prColor,
        labelPillColor = labelPillColor,
        onLabelPillColor = onLabelPillColor,
        textColor = textColor,
        paints = paints
    )
    drawChartAnnotations(
        frame = toFrame,
        alpha = toAlpha,
        barBottom = barBottom,
        prColor = prColor,
        labelPillColor = labelPillColor,
        onLabelPillColor = onLabelPillColor,
        textColor = textColor,
        paints = paints
    )
}

private fun DrawScope.drawMorphedGridlines(
    fromFrame: ChartFrameLayout?,
    fromAlpha: Float,
    toFrame: ChartFrameLayout,
    toAlpha: Float,
    startX: Float,
    endX: Float,
    fallbackY: Float,
    gridColor: Color
) {
    if (fromFrame != null && fromAlpha > 0.02f) {
        drawChartGridlines(
            fromFrame.labelVals, fromFrame.yMap, startX, endX,
            fallbackY, gridColor.copy(alpha = gridColor.alpha * fromAlpha)
        )
    }
    if (toAlpha > 0.02f) {
        drawChartGridlines(
            toFrame.labelVals, toFrame.yMap, startX, endX,
            fallbackY, gridColor.copy(alpha = gridColor.alpha * toAlpha)
        )
    }
}

private fun DrawScope.drawChartAnnotations(
    frame: ChartFrameLayout?,
    alpha: Float,
    barBottom: Float,
    prColor: Color,
    labelPillColor: Color,
    onLabelPillColor: Color,
    textColor: Color,
    paints: ChartPaintSet
) {
    if (frame == null || alpha <= 0.02f) return
    drawYLabelPills(
        pills = frame.labelPills,
        prColor = prColor,
        labelPillColor = labelPillColor,
        onLabelPillColor = onLabelPillColor,
        paints = paints,
        alpha = alpha
    )
    drawChartDateAxis(
        dateTicks = frame.dateTicks,
        barBottom = barBottom,
        canvasHeight = size.height,
        textColor = textColor.copy(alpha = textColor.alpha * alpha),
        datePaint = paints.dateAxis
    )
}

private fun DrawScope.drawChartGridlines(
    labelVals: List<Double>,
    yMap: Map<Double, Float>,
    startX: Float,
    endX: Float,
    fallbackY: Float,
    gridColor: Color
) {
    labelVals.forEach { value ->
        val y = yMap[value] ?: fallbackY
        drawLine(
            color = gridColor,
            start = Offset(startX, y),
            end = Offset(endX, y),
            strokeWidth = 1.dp.toPx()
        )
    }
}

private fun DrawScope.drawMorphedBars(
    fromBars: List<ChartBarGeometry>,
    toBars: List<ChartBarGeometry>,
    progress: Float,
    barBottom: Float,
    cornerRadius: Float,
    selectedIndex: Int?,
    primaryColor: Color,
    barTonalColor: Color,
    reusablePath: Path
) {
    val morphed = interpolateChartBars(fromBars, toBars, progress)
    morphed.forEachIndexed { index, (bar, latestPair) ->
        val srcColor = if (latestPair.first) primaryColor else barTonalColor
        val dstColor = if (index == selectedIndex || latestPair.second) primaryColor else barTonalColor
        val barColor = if (progress >= 1f) dstColor else lerpColor(srcColor, dstColor, progress)

        val poly = roundedPolygon(
            listOf(Offset(bar.x0, barBottom), Offset(bar.x0, bar.yL), Offset(bar.x1, bar.yR), Offset(bar.x1, barBottom)),
            cornerRadius
        ) { corner -> if (corner < 2) bar.leftRounding else bar.rightRounding }
        reusablePath.reset()
        reusablePath.moveTo(poly.start.x, poly.start.y)
        poly.ops.forEach { op ->
            reusablePath.lineTo(op.lineTo.x, op.lineTo.y)
            reusablePath.quadraticTo(op.control.x, op.control.y, op.end.x, op.end.y)
        }
        reusablePath.close()
        drawPath(reusablePath, barColor)
    }
}

private fun DrawScope.drawChartDateAxis(
    dateTicks: List<CachedDateTick>,
    barBottom: Float,
    canvasHeight: Float,
    textColor: Color,
    datePaint: android.graphics.Paint
) {
    val tickColor = textColor.copy(alpha = textColor.alpha * 0.4f)
    val tickHeight = 5.dp.toPx()
    val strokeW = 1.dp.toPx()
    val labelY = canvasHeight - 6.dp.toPx()
    datePaint.color = textColor.copy(alpha = textColor.alpha * 0.65f).toArgb()

    dateTicks.forEach { pt ->
        drawLine(
            color = tickColor,
            start = Offset(pt.x, barBottom),
            end = Offset(pt.x, barBottom + tickHeight),
            strokeWidth = strokeW
        )
        datePaint.textAlign = pt.align
        drawContext.canvas.nativeCanvas.drawText(
            pt.label,
            pt.x,
            labelY,
            datePaint
        )
    }
}

@Composable
private fun ChartScrubTooltip(
    session: SessionPoint,
    index: Int,
    sessionCount: Int,
    totalWidth: androidx.compose.ui.unit.Dp,
    weightUnit: String,
    plotValue: (SessionPoint) -> Double,
    fullDateFormatter: DateTimeFormatter
) {
    val dateStr = fullDateFormatter.format(Instant.ofEpochMilli(session.date).atZone(ZoneId.systemDefault()))
    val paddingLeft = 8.dp
    val paddingRight = 8.dp
    val slotWidthDp = (totalWidth - paddingLeft - paddingRight) / sessionCount
    val tooltipWidth = 145.dp
    val targetX = paddingLeft + (slotWidthDp * (index + 0.5f)) - (tooltipWidth / 2)
    val clampedX = targetX.coerceIn(8.dp, (totalWidth - tooltipWidth - 8.dp).coerceAtLeast(8.dp))

    Card(
        modifier = Modifier
            .padding(start = clampedX, top = 2.dp)
            .width(tooltipWidth)
            .clip(RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = dateStr,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
            )
            Text(
                text = "${formatMaxTwoDecimals(plotValue(session))} $weightUnit",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "${session.totalSets} ${globalLocalization.labelSets} • " +
                    "${session.totalReps} ${globalLocalization.labelReps}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}
