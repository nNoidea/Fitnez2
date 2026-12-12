package com.nnoidea.fitnez2.ui.components

import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.nnoidea.fitnez2.ui.components.haptics.HapticEngine
import com.nnoidea.fitnez2.ui.components.haptics.PopHapticMode
import com.nnoidea.fitnez2.ui.components.haptics.SliderTickMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HapticsSsotTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun testHapticEngine_methodsExecuteSafely() {
        HapticEngine.performClick(context, 0.60f)
        HapticEngine.performSpringSnap(context, 1.0f)
        HapticEngine.performClockBack(context, 0.20f)
        HapticEngine.performConfirm(null)
        HapticEngine.performReject(null)
    }

    @Test
    fun primitiveFeedback_respectsMissingMotorAndSupportedMultiStageEffects() {
        val vibrator = shadowOf(context.getSystemService(VibratorManager::class.java).defaultVibrator)
        val tick = VibrationEffect.Composition.PRIMITIVE_TICK
        val click = VibrationEffect.Composition.PRIMITIVE_CLICK
        vibrator.setSupportedPrimitives(listOf(tick, click))
        vibrator.setHasVibrator(false)
        assertFalse(HapticEngine.playPrimitive(context, tick, 0.3f))
        assertFalse(vibrator.isVibrating)
        vibrator.setHasVibrator(true)
        HapticEngine.executePopMode(context, null, PopHapticMode.LINEAGE_COMPOUND, 0.5f)
        assertEquals(2, vibrator.primitiveSegmentsInPrimitiveEffects.size)
        HapticEngine.executePopMode(context, null, PopHapticMode.DOUBLE_PRIMITIVE_CLICK, 0.5f)
        assertEquals(2, vibrator.primitiveSegmentsInPrimitiveEffects.size)
    }

    @Test
    @Config(sdk = [31])
    fun olderDevices_usePublicThresholdAndSegmentFeedback() {
        val feedback = mutableListOf<Int>()
        val view = object : View(context) {
            override fun performHapticFeedback(feedbackConstant: Int, flags: Int): Boolean {
                feedback.add(feedbackConstant)
                return true
            }
        }
        HapticEngine.executePopMode(context, view, PopHapticMode.GESTURE_THRESHOLD, 1f)
        HapticEngine.executeSliderTickMode(context, view, SliderTickMode.SEGMENT_TICK, 1f)
        HapticEngine.executeSliderTickMode(context, view, SliderTickMode.SEGMENT_FREQUENT_TICK, 1f)
        HapticEngine.executePopMode(context, view, PopHapticMode.NONE, 1f)
        HapticEngine.executeSliderTickMode(context, view, SliderTickMode.NONE, 1f)
        assertEquals(listOf(HapticFeedbackConstants.CONFIRM, HapticFeedbackConstants.CLOCK_TICK,
            HapticFeedbackConstants.CLOCK_TICK), feedback)
    }

    @Test
    fun rejectedComposition_usesPredefinedFallback() {
        val vibrator = shadowOf(context.getSystemService(VibratorManager::class.java).defaultVibrator)
        vibrator.setHasVibrator(true)
        val click = VibrationEffect.Composition.PRIMITIVE_CLICK
        vibrator.setSupportedPrimitives(listOf(click))
        assertTrue(HapticEngine.playPrimitive(context, click, Float.NaN))
        assertTrue(vibrator.isVibrating)
        assertTrue(vibrator.primitiveSegmentsInPrimitiveEffects.isEmpty())
    }

    @Test
    @Config(sdk = [31, 34])
    fun unsupportedHaptics_usePlatformEffectsInsteadOfSilentCompositions() {
        val vibrator = shadowOf(context.getSystemService(VibratorManager::class.java).defaultVibrator)
        vibrator.setHasVibrator(true)
        vibrator.setSupportedPrimitives(listOf(VibrationEffect.Composition.PRIMITIVE_CLICK))
        HapticEngine.executeSliderTickMode(context, null, SliderTickMode.PRIMITIVE_LOW_TICK, 0.5f)
        assertTrue(vibrator.isVibrating)
        assertTrue("Unsupported low tick", vibrator.primitiveSegmentsInPrimitiveEffects.isEmpty())
        HapticEngine.executePopMode(context, null, PopHapticMode.SPRING_SNAP, 1f)
        assertTrue("Partial support must fall back", vibrator.primitiveSegmentsInPrimitiveEffects.isEmpty())
        vibrator.setSupportedPrimitives(listOf(
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, VibrationEffect.Composition.PRIMITIVE_CLICK
        ))
        HapticEngine.performSpringSnap(context)
        assertEquals(2, vibrator.primitiveSegmentsInPrimitiveEffects.size)
    }
}
