package com.nnoidea.fitnez2.ui.components.navigation

import android.graphics.BitmapFactory
import androidx.annotation.RawRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.nnoidea.fitnez2.R
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import java.time.LocalDate
import java.time.Month
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal enum class SeasonalTheme { Winter, Spring, Summer, Autumn }

/**
 * Shows each seasonal nod for ~1 month max so the drawer header stays clean the rest of the year:
 * - Winter (New Year): Dec 15 – Jan 14
 * - Spring (Blossom): Apr 1 – Apr 30
 * - Summer (Vacations): Jul 1 – Jul 31
 * - Autumn (Leaves): Oct 1 – Oct 31
 */
internal fun seasonalThemeFor(date: LocalDate): SeasonalTheme? = when {
    (date.month == Month.DECEMBER && date.dayOfMonth >= 15) ||
        (date.month == Month.JANUARY && date.dayOfMonth <= 14) -> SeasonalTheme.Winter
    date.month == Month.APRIL -> SeasonalTheme.Spring
    date.month == Month.JULY -> SeasonalTheme.Summer
    date.month == Month.OCTOBER -> SeasonalTheme.Autumn
    else -> null
}

@Composable
private fun rememberEmojiBitmap(@RawRes resId: Int): ImageBitmap {
    val resources = LocalResources.current
    return remember(resId, resources) {
        resources.openRawResource(resId).use { BitmapFactory.decodeStream(it).asImageBitmap() }
    }
}

@Composable
internal fun SeasonalTitleArt(season: SeasonalTheme, titleWidth: Int, modifier: Modifier = Modifier) {
    val primaryEmoji = rememberEmojiBitmap(
        when (season) {
            SeasonalTheme.Winter -> R.raw.emoji_snowflake
            SeasonalTheme.Spring -> R.raw.emoji_blossom
            SeasonalTheme.Summer -> R.raw.emoji_sparkles
            SeasonalTheme.Autumn -> R.raw.emoji_maple_leaf
        }
    )
    val secondaryEmoji = if (season == SeasonalTheme.Autumn) {
        rememberEmojiBitmap(R.raw.emoji_fallen_leaf)
    } else {
        null
    }
    val phase = rememberInfiniteTransition(label = "Drawer weather").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(10_000, easing = LinearEasing)),
        label = "Seasonal drift"
    )
    Canvas(modifier.clipToBounds().testTag("drawer_season")) {
        val pxPerDp = density
        val width = size.width / pxPerDp
        val height = size.height / pxPerDp
        val time = phase.value
        // Read the animation clock only in the draw pass so layout and text never recompose.
        drawEmojiParticles(season, width, height, pxPerDp, time, primaryEmoji, secondaryEmoji)
        withTransform({ scale(pxPerDp, pxPerDp, Offset.Zero) }) {
            if (width - titleWidth / density >= 76f) {
                val wave = sin(time * 4f * PI.toFloat())
                val x = if (layoutDirection == LayoutDirection.Ltr) width - 46f else 46f
                withTransform({
                    translate(x, height / 2f + 2f * wave)
                    rotate(wave * 6f, Offset.Zero)
                }) {
                    when (season) {
                        SeasonalTheme.Winter -> drawSnowman(wave)
                        SeasonalTheme.Spring -> drawFlower(time)
                        SeasonalTheme.Summer -> drawSun(time)
                        SeasonalTheme.Autumn -> drawAcorn()
                    }
                    drawSmile(time)
                }
            }
        }
    }
}

private fun DrawScope.drawEmojiParticles(
    season: SeasonalTheme,
    widthDp: Float,
    heightDp: Float,
    pxPerDp: Float,
    time: Float,
    primary: ImageBitmap,
    secondary: ImageBitmap?
) {
    val count = when (season) {
        SeasonalTheme.Winter -> 12
        SeasonalTheme.Spring -> 9
        SeasonalTheme.Summer -> 8
        SeasonalTheme.Autumn -> 9
    }
    repeat(count) { i ->
        val lane = (i * 0.618f + 0.06f) % 1f
        val progress = (time * (1 + i % 2) + i * 0.414f) % 1f
        val angle = progress * 2f * PI.toFloat()
        val fade = sin(PI.toFloat() * progress).coerceIn(0f, 1f)
        val baseSizeDp = when (season) {
            SeasonalTheme.Winter -> 10f + (i % 3) * 2.5f
            SeasonalTheme.Summer -> (10f + (i % 3) * 2.5f) * (0.6f + 0.4f * fade)
            SeasonalTheme.Spring, SeasonalTheme.Autumn -> 11f + (i % 3) * 2.5f
        }
        val posDp = when (season) {
            SeasonalTheme.Winter -> Offset(lane * widthDp + 8f * sin(angle + i), progress * heightDp)
            SeasonalTheme.Summer -> Offset(
                lane * widthDp,
                heightDp * (0.5f + 0.34f * sin(i * 5f)) + 4f * cos(angle)
            )
            SeasonalTheme.Spring, SeasonalTheme.Autumn -> Offset(
                progress * widthDp,
                (0.14f + lane * 0.72f) * heightDp + 7f * sin(angle + i)
            )
        }
        val rotationDeg = when (season) {
            SeasonalTheme.Winter -> 60f * progress + (i % 4) * 15f
            SeasonalTheme.Summer -> 12f * sin(angle + i)
            SeasonalTheme.Spring, SeasonalTheme.Autumn -> 35f * cos(angle + i) + 140f * progress
        }
        val bitmap = if (secondary != null && i % 2 == 1) secondary else primary
        val sizePx = (baseSizeDp * pxPerDp).roundToInt().coerceAtLeast(1)
        val halfPx = sizePx / 2
        withTransform({
            translate(posDp.x * pxPerDp, posDp.y * pxPerDp)
            rotate(rotationDeg, Offset.Zero)
        }) {
            drawImage(
                image = bitmap,
                dstOffset = IntOffset(-halfPx, -halfPx),
                dstSize = IntSize(sizePx, sizePx),
                alpha = fade * 0.85f,
                filterQuality = FilterQuality.Medium
            )
        }
    }
}

private val faceInk = Color(0xFF4A3033)

private fun DrawScope.drawSmile(time: Float) {
    val blink = (time * 3f) % 1f > 0.96f
    for (side in -1..1 step 2) {
        val eye = Offset(side * 5.5f, -1.5f)
        drawLine(faceInk, eye, eye + Offset(0f, if (blink) 0f else 1.8f), 2.6f, StrokeCap.Round)
        drawCircle(Color(0xFFFF8375), 2.2f, Offset(side * 9f, 2f))
    }
    drawArc(faceInk, 20f, 140f, false, Offset(-3f, 0f), Size(6f, 6f), style = Stroke(1.7f, cap = StrokeCap.Round))
}

private fun DrawScope.drawSnowman(wave: Float) {
    val hat = Color(0xFF5574C8)
    val scarf = Color(0xFFE85662)
    drawCircle(Color(0xFFBDE4FC), 17f, Offset(0f, 15f))
    drawCircle(Color(0xFFF9FDFF), 15f, Offset(-1f, 15f))
    drawCircle(Color(0xFF426489), 1.7f, Offset(0f, 24f))
    drawCircle(Color(0xFFBDE4FC), 16f, Offset.Zero)
    drawCircle(Color.White, 14.5f, Offset(-0.5f, -0.5f))
    drawLine(scarf, Offset(8f, 12f), Offset(23f, 17f + wave * 3f), 6f, StrokeCap.Round)
    drawRoundRect(scarf, Offset(-14f, 10f), Size(28f, 7f), CornerRadius(4f))
    rotate(-10f, Offset.Zero) {
        drawArc(hat, 180f, 180f, true, Offset(-14f, -23f), Size(28f, 28f))
        drawCircle(Color(0xFF95BDFF), 5f, Offset(0f, -26f))
        drawRoundRect(Color(0xFF809FF4), Offset(-17f, -12f), Size(34f, 6f), CornerRadius(3f))
    }
}

private fun DrawScope.drawFlower(time: Float) {
    repeat(8) { i ->
        rotate(i * 45f + time * 90f, Offset.Zero) {
            drawCircle(if (i % 2 == 0) Color(0xFFFF83B2) else Color(0xFFFFAED0), 9f, Offset(0f, -17f))
        }
    }
    drawCircle(Color(0xFFFFE586), 14f, Offset.Zero)
}

private fun DrawScope.drawSun(time: Float) {
    repeat(12) { i ->
        rotate(i * 30f + time * 90f, Offset.Zero) {
            drawLine(Color(0xFFFFAD2E), Offset(0f, -23f), Offset(0f, -28f), 4f, StrokeCap.Round)
        }
    }
    drawCircle(Color(0xFFFFB632), 19f, Offset.Zero)
    drawCircle(Color(0xFFFFDF63), 17f, Offset(-0.5f, -1f))
}

private fun DrawScope.drawAcorn() {
    val cap = Color(0xFF955337)
    drawOval(Color(0xFFF6AB51), Offset(-17f, -16f), Size(34f, 38f))
    drawLine(cap, Offset(0f, -17f), Offset(4f, -27f), 4f, StrokeCap.Round)
    rotate(24f, Offset(3f, -21f)) {
        drawOval(Color(0xFF81A64B), Offset(1f, -25f), Size(17f, 8f))
    }
    drawRoundRect(cap, Offset(-21f, -20f), Size(42f, 14f), CornerRadius(7f))
    drawLine(Color(0xFFCD8654), Offset(-13f, -15f), Offset(-6f, -15f), 3f, StrokeCap.Round)
}

@Preview(showBackground = true, widthDp = 296)
@Composable
internal fun SeasonalTitlesPreview() {
    Fitnez2Theme {
        Column {
            SeasonalTheme.entries.forEach { DrawerBrandHeader(it) }
        }
    }
}
