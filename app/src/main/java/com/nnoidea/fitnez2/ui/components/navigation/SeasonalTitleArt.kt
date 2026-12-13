package com.nnoidea.fitnez2.ui.components.navigation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.nnoidea.fitnez2.ui.theme.Fitnez2Theme
import java.time.Month
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class Season { Winter, Spring, Summer, Autumn }

@Composable
internal fun SeasonalTitleArt(month: Month, titleWidth: Int, modifier: Modifier = Modifier) {
    val season = when (month.value) {
        in 3..5 -> Season.Spring
        in 6..8 -> Season.Summer
        in 9..11 -> Season.Autumn
        else -> Season.Winter
    }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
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
        // Draw in dp and read the clock only in the draw pass, leaving layout and text untouched.
        withTransform({ scale(pxPerDp, pxPerDp, Offset.Zero) }) {
            drawWeather(season, width, height, time, dark)
            if (width - titleWidth / density >= 76f) {
                val wave = sin(time * 4f * PI.toFloat())
                val x = if (layoutDirection == LayoutDirection.Ltr) width - 46f else 46f
                withTransform({
                    translate(x, height / 2f + 2f * wave)
                    rotate(wave * 6f, Offset.Zero)
                }) {
                    when (season) {
                        Season.Winter -> drawSnowman(wave)
                        Season.Spring -> drawFlower(time)
                        Season.Summer -> drawSun(time)
                        Season.Autumn -> drawAcorn()
                    }
                    drawSmile(time)
                }
            }
        }
    }
}

private fun DrawScope.drawWeather(season: Season, width: Float, height: Float, time: Float, dark: Boolean) {
    val ink = when (season) {
        Season.Winter -> if (dark) Color(0xFFD8F3FF) else Color(0xFF579DD4)
        Season.Spring -> if (dark) Color(0xFFFFBADA) else Color(0xFFE55791)
        Season.Summer -> if (dark) Color(0xFFFFDE75) else Color(0xFFE09512)
        Season.Autumn -> if (dark) Color(0xFFFFB269) else Color(0xFFD66C28)
    }
    val count = if (season == Season.Winter) 24 else 12
    repeat(count) { i ->
        val lane = (i * 0.618f + 0.05f) % 1f
        val progress = (time * (1 + i % 3) + i * 0.381f) % 1f
        val angle = progress * 2f * PI.toFloat()
        val fade = sin(PI.toFloat() * progress).coerceIn(0f, 1f)
        val color = ink.copy(alpha = fade * 0.78f)
        when (season) {
            Season.Winter -> {
                val point = Offset(lane * width + 8f * sin(angle + i), progress * height)
                if (i % 4 == 0) {
                    repeat(3) { arm ->
                        rotate(arm * 60f + 60f * progress, point) {
                            drawLine(color, point - Offset(4f, 0f), point + Offset(4f, 0f), 1.5f, StrokeCap.Round)
                        }
                    }
                } else {
                    drawCircle(color, 1f + i % 3 * 0.65f, point)
                }
            }
            Season.Summer -> {
                val point = Offset(lane * width, height * (0.5f + 0.36f * sin(i * 5f)) + 4f * cos(angle))
                val ray = 4f * fade
                drawLine(color, point - Offset(ray, 0f), point + Offset(ray, 0f), 1.6f, StrokeCap.Round)
                drawLine(color, point - Offset(0f, ray), point + Offset(0f, ray), 1.6f, StrokeCap.Round)
            }
            Season.Spring, Season.Autumn -> {
                val autumn = season == Season.Autumn
                val point = Offset(progress * width, (0.1f + lane * 0.8f) * height + 8f * sin(angle + i))
                if (autumn && i % 3 == 0) {
                    drawLine(color.copy(alpha = fade * 0.36f), point - Offset(32f, 0f), point - Offset(9f, 0f), 2f, StrokeCap.Round)
                }
                rotate(35f * cos(angle + i) + 180f * progress, point) {
                    drawOval(color, point - Offset(5f, 2.5f), Size(10f, 5f))
                    if (autumn) drawLine(color, point, point + Offset(7f, 0f), 1.2f, StrokeCap.Round)
                }
            }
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
            listOf(Month.DECEMBER, Month.MARCH, Month.JUNE, Month.SEPTEMBER).forEach { DrawerBrandHeader(it) }
        }
    }
}
