package com.nnoidea.fitnez2.ui.components.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Modern Android 12+ (API 31+) hardware actuator engine.
 *
 * Directly interfaces with the device's [VibratorManager] and LRA motor using
 * rich composition primitives:
 * - [VibrationEffect.Composition.PRIMITIVE_LOW_TICK] (ultra-crisp slider detent)
 * - [VibrationEffect.Composition.PRIMITIVE_CLICK] (discrete mechanical click)
 * - [VibrationEffect.Composition.PRIMITIVE_QUICK_RISE] (spring-tension swell)
 * - [VibrationEffect.Composition.PRIMITIVE_THUD] (deep physical thump)
 * - [VibrationEffect.Composition.PRIMITIVE_SPIN] (rotational detent)
 *
 * Targets API 31+ directly with zero legacy Android 8–10 fallback ladders.
 */
object HapticEngine {

    private fun getVibrator(context: Context): Vibrator? {
        return try {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Sends a rich [VibrationEffect] directly to the LRA actuator using hardware feedback usage.
     */
    fun vibrateEffect(context: Context, effect: VibrationEffect): Boolean {
        return try {
            val vibrator = getVibrator(context) ?: return false
            if (!vibrator.hasVibrator()) return false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else {
                vibrator.vibrate(effect)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Plays a discrete LRA primitive at a scaled intensity.
     */
    fun playPrimitive(context: Context, primitiveId: Int, scale: Float): Boolean {
        val clampedScale = scale.coerceIn(0.1f, 1.0f)
        val effect = VibrationEffect.startComposition()
            .addPrimitive(primitiveId, clampedScale)
            .compose()
        return vibrateEffect(context, effect)
    }

    /**
     * Plays a crisp, light hardware click for button/card taps.
     */
    fun performClick(context: Context, scale: Float = 0.5f) {
        playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_CLICK, scale)
    }

    /**
     * Plays a two-stage Spring Snap (quick rise swell + tactile click) for threshold crossings.
     */
    fun performSpringSnap(context: Context, scale: Float = HapticDefaults.PopScale) {
        val clampedScale = scale.coerceIn(0.1f, 1.0f)
        val effect = VibrationEffect.startComposition()
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, (0.7f * clampedScale).coerceIn(0.1f, 1.0f))
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, clampedScale, 16)
            .compose()
        vibrateEffect(context, effect)
    }

    /**
     * Plays a subtle detent release when pulling back under a threshold.
     */
    fun performClockBack(context: Context, scale: Float = HapticDefaults.SwipeTickScale) {
        val clampedScale = scale.coerceIn(0.1f, 1.0f)
        val effect = VibrationEffect.startComposition()
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.7f * clampedScale).coerceIn(0.1f, 1.0f))
            .compose()
        vibrateEffect(context, effect)
    }

    /**
     * Standard view-based affirmative confirmation (e.g. dialog confirm, item commit).
     */
    fun performConfirm(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.CONFIRM, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }
    }

    /**
     * Standard view-based error or reject feedback (e.g. validation error, illegal action).
     */
    fun performReject(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.REJECT, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        }
    }

    /**
     * Standard view-based gesture start feedback.
     */
    fun performGestureStart(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.GESTURE_START, 0)
        }
    }

    /**
     * Standard view-based clock tick feedback for sliders, charts, and step toggles.
     */
    fun performClockTick(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.CLOCK_TICK, 0)
        }
    }

    /**
     * Standard view-based keyboard tap feedback.
     */
    fun performKeyboardTap(view: View?) {
        view?.let {
            performViewHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP, 0)
        }
    }

    /**
     * Plays a raw Android [HapticFeedbackConstants] value through the unified [HapticEngine].
     */
    fun performViewFeedback(view: View?, feedbackConstant: Int) {
        view?.let {
            performViewHaptic(it, feedbackConstant, 0)
        }
    }

    /**
     * Full execution dispatcher for configured [PopHapticMode] threshold POPs.
     */
    fun executePopMode(
        context: Context,
        view: View?,
        mode: PopHapticMode,
        scale: Float,
        durationMs: Long = 50L,
        amplitude: Int = 255,
        ignoreViewSetting: Boolean = true
    ) {
        val flags = if (ignoreViewSetting) HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING else 0
        val clampedScale = scale.coerceIn(0.1f, 1.0f)

        when (mode) {
            PopHapticMode.SPRING_SNAP -> performSpringSnap(context, clampedScale)
            PopHapticMode.PRIMITIVE_THUD -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_THUD, clampedScale)
            PopHapticMode.LINEAGE_COMPOUND,
            PopHapticMode.PRIMITIVE_CLICK,
            PopHapticMode.DOUBLE_PRIMITIVE_CLICK,
            PopHapticMode.EFFECT_HEAVY_CLICK,
            PopHapticMode.EFFECT_POP,
            PopHapticMode.STRONG_POP,
            PopHapticMode.DOUBLE_PULSE -> executePrimitivePop(context, mode, clampedScale, durationMs, amplitude)
            PopHapticMode.GESTURE_THRESHOLD,
            PopHapticMode.CONFIRM,
            PopHapticMode.REJECT,
            PopHapticMode.LONG_PRESS -> executeViewPop(view, mode, flags)
            PopHapticMode.NONE -> { /* Silent */ }
        }
    }

    private fun executePrimitivePop(
        context: Context,
        mode: PopHapticMode,
        clampedScale: Float,
        durationMs: Long,
        amplitude: Int
    ) {
        when (mode) {
            PopHapticMode.LINEAGE_COMPOUND -> {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, clampedScale)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, clampedScale, 52)
                    .compose()
                vibrateEffect(context, effect)
            }
            PopHapticMode.PRIMITIVE_CLICK -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_CLICK, clampedScale)
            PopHapticMode.DOUBLE_PRIMITIVE_CLICK -> {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, clampedScale)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, clampedScale, 40)
                    .compose()
                vibrateEffect(context, effect)
            }
            PopHapticMode.EFFECT_HEAVY_CLICK -> vibratePredefined(context, PopHapticMode.EFFECT_HEAVY_CLICK)
            PopHapticMode.EFFECT_POP -> vibratePredefined(context, PopHapticMode.EFFECT_POP)
            PopHapticMode.STRONG_POP -> {
                val amp = (amplitude * clampedScale).toInt().coerceIn(1, 255)
                vibrateEffect(context, VibrationEffect.createOneShot(durationMs, amp))
            }
            PopHapticMode.DOUBLE_PULSE -> {
                val amp = (amplitude * clampedScale).toInt().coerceIn(1, 255)
                val effect = VibrationEffect.createWaveform(longArrayOf(0, 20, 25, 25), intArrayOf(0, amp, 0, amp), -1)
                vibrateEffect(context, effect)
            }
            else -> Unit
        }
    }

    private fun executeViewPop(view: View?, mode: PopHapticMode, flags: Int) {
        val targetView = view ?: return
        val constant = when (mode) {
            PopHapticMode.GESTURE_THRESHOLD ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
                } else {
                    23
                }
            PopHapticMode.CONFIRM -> HapticFeedbackConstants.CONFIRM
            PopHapticMode.REJECT -> HapticFeedbackConstants.REJECT
            PopHapticMode.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            else -> return
        }
        performViewHaptic(targetView, constant, flags)
    }

    /**
     * Full execution dispatcher for configured [SliderTickMode] continuous ticks.
     */
    fun executeSliderTickMode(
        context: Context,
        view: View?,
        mode: SliderTickMode,
        scale: Float,
        ignoreViewSetting: Boolean = true
    ) {
        val flags = if (ignoreViewSetting) HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING else 0
        val clampedScale = scale.coerceIn(0.1f, 1.0f)

        when (mode) {
            SliderTickMode.PRIMITIVE_LOW_TICK -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_LOW_TICK, clampedScale)
            SliderTickMode.PRIMITIVE_TICK -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_TICK, clampedScale)
            SliderTickMode.PRIMITIVE_SPIN -> playPrimitive(context, VibrationEffect.Composition.PRIMITIVE_SPIN, clampedScale)
            SliderTickMode.EFFECT_TICK -> vibratePredefined(context, SliderTickMode.EFFECT_TICK)
            SliderTickMode.MICRO_PULSE -> {
                val amp = (120 * clampedScale).toInt().coerceIn(10, 255)
                vibrateEffect(context, VibrationEffect.createOneShot(10L, amp))
            }
            SliderTickMode.LINEAGE_SLIDER_TICK,
            SliderTickMode.SEGMENT_TICK,
            SliderTickMode.SEGMENT_FREQUENT_TICK,
            SliderTickMode.CLOCK_TICK -> executeViewSliderTick(view, mode, flags)
            SliderTickMode.NONE -> { /* Silent */ }
        }
    }

    private fun executeViewSliderTick(view: View?, mode: SliderTickMode, flags: Int) {
        val targetView = view ?: return
        val constant = when (mode) {
            SliderTickMode.LINEAGE_SLIDER_TICK -> 23
            SliderTickMode.SEGMENT_TICK ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.SEGMENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            SliderTickMode.SEGMENT_FREQUENT_TICK ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            SliderTickMode.CLOCK_TICK -> HapticFeedbackConstants.CLOCK_TICK
            else -> return
        }
        performViewHaptic(targetView, constant, flags)
    }

    /**
     * Resolves and plays a prebaked [VibrationEffect]. Wrapped in try/catch because
     * an id the running platform does not recognise throws from createPredefined.
     */
    private fun vibratePredefined(context: Context, mode: PopHapticMode) {
        val id = predefinedEffectId(mode) ?: return
        try {
            vibrateEffect(context, VibrationEffect.createPredefined(id))
        } catch (_: Throwable) { /* Unsupported on this platform */ }
    }

    private fun vibratePredefined(context: Context, mode: SliderTickMode) {
        val id = predefinedEffectId(mode) ?: return
        try {
            vibrateEffect(context, VibrationEffect.createPredefined(id))
        } catch (_: Throwable) { /* Unsupported on this platform */ }
    }

    private fun performViewHaptic(view: View, feedbackConstant: Int, flags: Int) {
        try {
            view.performHapticFeedback(feedbackConstant, flags)
        } catch (_: Throwable) {
            try {
                view.performHapticFeedback(feedbackConstant)
            } catch (_: Throwable) {}
        }
    }
}
